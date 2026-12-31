package com.smartinspect.integrations;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.Socket;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import javax.net.ssl.SNIHostName;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

@Component
class JdkWebhookTransport implements WebhookTransport {
    private final ObjectMapper json=new ObjectMapper();

    @Override public int send(String provider,URI originalUrl,String secret,String payload,long timestamp)throws Exception{
        if(!"https".equalsIgnoreCase(originalUrl.getScheme())||originalUrl.getHost()==null)throw new IllegalArgumentException("Callback URL must use HTTPS");
        InetAddress[] resolved=InetAddress.getAllByName(originalUrl.getHost());
        if(resolved.length==0)throw new IllegalArgumentException("Callback host did not resolve");
        for(InetAddress address:resolved)if(isBlocked(address))throw new IllegalArgumentException("Callback host resolves to a private or local address");
        URI url=originalUrl;
        String body=payload;
        if("WECHAT_WORK".equals(provider))body=json.writeValueAsString(Map.of("msgtype","markdown","markdown",Map.of("content","SmartInspect 回调事件\n```json\n"+payload+"\n```")));
        else if("DINGTALK".equals(provider)){String sign=Base64.getEncoder().encodeToString(hmac(secret,timestamp+"\n"+secret));String separator=url.getRawQuery()==null?"?":"&";url=URI.create(url+separator+"timestamp="+timestamp+"&sign="+URLEncoder.encode(sign,StandardCharsets.UTF_8));body=json.writeValueAsString(Map.of("msgtype","text","text",Map.of("content","SmartInspect 回调事件: "+payload)));}
        byte[] bytes=body.getBytes(StandardCharsets.UTF_8);
        String requestTarget=(url.getRawPath()==null||url.getRawPath().isEmpty()?"/":url.getRawPath())+(url.getRawQuery()==null?"":"?"+url.getRawQuery());
        int port=url.getPort()<0?443:url.getPort();
        try(Socket pinned=new Socket()){
            pinned.connect(new InetSocketAddress(resolved[0],port),3000);
            try(SSLSocket tls=(SSLSocket)((SSLSocketFactory)SSLSocketFactory.getDefault()).createSocket(pinned,url.getHost(),port,true)){
                SSLParameters parameters=tls.getSSLParameters();parameters.setEndpointIdentificationAlgorithm("HTTPS");
                if(!url.getHost().contains(":" )&&!url.getHost().matches("[0-9.]+"))parameters.setServerNames(java.util.List.of(new SNIHostName(url.getHost())));
                tls.setSSLParameters(parameters);tls.setSoTimeout(5000);tls.startHandshake();
                String host=url.getHost()+(url.getPort()<0?"":":"+url.getPort());
                String request="POST "+requestTarget+" HTTP/1.1\r\nHost: "+host+"\r\nContent-Type: application/json; charset=utf-8\r\nContent-Length: "+bytes.length+"\r\nConnection: close\r\nX-SmartInspect-Timestamp: "+timestamp+"\r\nX-SmartInspect-Signature: sha256="+HexFormat.of().formatHex(hmac(secret,timestamp+"."+payload))+"\r\n\r\n";
                tls.getOutputStream().write(request.getBytes(StandardCharsets.US_ASCII));tls.getOutputStream().write(bytes);tls.getOutputStream().flush();
                String statusLine=new BufferedReader(new InputStreamReader(tls.getInputStream(),StandardCharsets.US_ASCII)).readLine();
                if(statusLine==null||!statusLine.matches("HTTP/1\\.[01] [0-9]{3}.*"))throw new IllegalStateException("Invalid callback HTTP response");
                return Integer.parseInt(statusLine.substring(9,12));
            }
        }
    }

    private boolean isBlocked(InetAddress address){
        if(address.isAnyLocalAddress()||address.isLoopbackAddress()||address.isLinkLocalAddress()||address.isSiteLocalAddress()||address.isMulticastAddress())return true;
        byte[] raw=address.getAddress();
        if(raw.length==16){return (raw[0]&0xfe)==0xfc;}
        int first=raw[0]&255,second=raw[1]&255;
        return first==100&&second>=64&&second<=127;
    }
    private byte[] hmac(String secret,String text)throws Exception{Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8),"HmacSHA256"));return mac.doFinal(text.getBytes(StandardCharsets.UTF_8));}
}
