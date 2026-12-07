package com.ilink.bravialink;

import android.content.Context;
import android.net.wifi.WifiManager;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.*;
import javax.xml.parsers.DocumentBuilderFactory;

final class SsdpScanner {
    interface Listener { void onDevice(TvDevice d); void onFinished(); void onError(String message); }
    private static final String GROUP="239.255.255.250";
    private final Context context;
    private final Listener listener;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private volatile boolean running;
    SsdpScanner(Context c, Listener l) { context=c.getApplicationContext(); listener=l; }
    void scan() { if (running) return; running=true; worker.execute(this::run); }
    void stop() { running=false; }
    void shutdown() { running=false; worker.shutdownNow(); }

    private void run() {
        WifiManager wm=(WifiManager)context.getSystemService(Context.WIFI_SERVICE);
        WifiManager.MulticastLock lock=null;
        try {
            if(wm!=null){ lock=wm.createMulticastLock("CastSsdp"); lock.setReferenceCounted(false); lock.acquire(); }
            try(MulticastSocket socket=new MulticastSocket()) {
                socket.setSoTimeout(600);
                InetAddress group=InetAddress.getByName(GROUP);
                String[] targets={"ssdp:all","urn:schemas-upnp-org:device:MediaRenderer:1","urn:dial-multiscreen-org:service:dial:1"};
                for(String target:targets) {
                    String req="M-SEARCH * HTTP/1.1\r\nHOST: "+GROUP+":1900\r\nMAN: \"ssdp:discover\"\r\nMX: 2\r\nST: "+target+"\r\n\r\n";
                    byte[] data=req.getBytes(StandardCharsets.US_ASCII);
                    socket.send(new DatagramPacket(data,data.length,group,1900));
                }
                ConcurrentHashMap<String,Boolean> seen=new ConcurrentHashMap<>();
                long end=System.currentTimeMillis()+7000;
                byte[] buf=new byte[8192];
                while(running && System.currentTimeMillis()<end) {
                    DatagramPacket p=new DatagramPacket(buf,buf.length);
                    try { socket.receive(p); } catch(SocketTimeoutException e) { continue; }
                    String raw=new String(p.getData(),p.getOffset(),p.getLength(),StandardCharsets.UTF_8);
                    String loc=header(raw,"LOCATION"), usn=header(raw,"USN"), server=header(raw,"SERVER"), st=header(raw,"ST");
                    String ip=p.getAddress().getHostAddress(), key=loc.isEmpty()?usn+ip:loc;
                    if(seen.putIfAbsent(key,true)!=null) continue;
                    resolve(loc,ip,server,st,usn);
                }
            }
        } catch(Exception e) { if(running) listener.onError("Ошибка поиска: "+e.getMessage()); }
        finally { if(lock!=null && lock.isHeld()) lock.release(); running=false; listener.onFinished(); }
    }

    private void resolve(String location,String ip,String server,String st,String usn) {
        String name="UPnP-устройство", detail=first(server,st,usn), protocol="DLNA / UPnP";
        if(!location.isEmpty()) try {
            URL u=new URL(location);
            if(!"http".equalsIgnoreCase(u.getProtocol()) || u.getUserInfo()!=null || !isPrivate(ip) || !ip.equals(u.getHost()))
                throw new SecurityException("Rejected non-local device description");
            HttpURLConnection c=(HttpURLConnection)u.openConnection();
            c.setInstanceFollowRedirects(false); c.setConnectTimeout(1200); c.setReadTimeout(1500);
            try(InputStream in=c.getInputStream()) {
                byte[] xml=readLimited(in,262144);
                DocumentBuilderFactory f=DocumentBuilderFactory.newInstance();
                f.setFeature(javax.xml.XMLConstants.FEATURE_SECURE_PROCESSING,true);
                f.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
                f.setFeature("http://xml.org/sax/features/external-general-entities",false);
                f.setFeature("http://xml.org/sax/features/external-parameter-entities",false);
                f.setXIncludeAware(false); f.setExpandEntityReferences(false);
                Document d=f.newDocumentBuilder().parse(new InputSource(new ByteArrayInputStream(xml)));
                name=value(d,"friendlyName");
                detail=(value(d,"manufacturer")+" "+value(d,"modelName")).trim();
                String all=(name+" "+detail).toLowerCase(Locale.ROOT);
                if(all.contains("sony")||all.contains("bravia")) protocol="Sony BRAVIA / UPnP";
            } finally { c.disconnect(); }
        } catch(Exception ignored) { }
        String all=(name+" "+server+" "+usn).toLowerCase(Locale.ROOT);
        if(all.contains("sony")||all.contains("bravia")) protocol="Sony BRAVIA";
        listener.onDevice(new TvDevice(location+ip,name,ip,protocol,detail));
    }
    private static boolean isPrivate(String ip) {
        try { byte[] b=InetAddress.getByName(ip).getAddress(); if(b.length!=4)return false;
            int a=b[0]&255,s=b[1]&255;
            return a==10||a==127||(a==172&&s>=16&&s<=31)||(a==192&&s==168)||(a==169&&s==254);
        } catch(Exception e){return false;}
    }
    private static String header(String raw,String key) {
        String prefix=key.toLowerCase(Locale.ROOT)+":";
        for(String line:raw.split("\\r?\\n")) if(line.toLowerCase(Locale.ROOT).startsWith(prefix)) return line.substring(line.indexOf(':')+1).trim();
        return "";
    }
    private static String value(Document d,String tag) {
        NodeList n=d.getElementsByTagName(tag); return n.getLength()==0?"":n.item(0).getTextContent().trim();
    }
    private static String first(String... values) {
        for(String v:values) if(v!=null&&!v.trim().isEmpty()) return v.trim(); return "";
    }
    private static byte[] readLimited(InputStream in,int max)throws Exception {
        ByteArrayOutputStream out=new ByteArrayOutputStream(); byte[] b=new byte[4096]; int n,total=0;
        while((n=in.read(b))!=-1){ total+=n; if(total>max)throw new IllegalStateException("Device description too large"); out.write(b,0,n); }
        return out.toByteArray();
    }
}
