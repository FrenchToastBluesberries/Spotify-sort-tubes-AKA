package web;

import com.sun.net.httpserver.HttpExchange;
import model.Track;
import java.io.*;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Parsing parameter HTTP, serialisasi JSON, dan pengiriman response. */
final class HttpUtils {
    private HttpUtils() {}

    static Map<String,String> query(String raw){
        Map<String,String> map=new HashMap<>();
        if(raw!=null)for(String pair:raw.split("&")){
            String[] p=pair.split("=",2);map.put(URLDecoder.decode(p[0],StandardCharsets.UTF_8),p.length==2?URLDecoder.decode(p[1],StandardCharsets.UTF_8):"");
        }
        return map;
    }
    static String quote(String s){
        StringBuilder b=new StringBuilder("\"");
        for(int i=0;i<s.length();i++){
            char c=s.charAt(i);
            switch(c){
                case '\\' -> b.append("\\\\"); case '"' -> b.append("\\\"");
                case '\n' -> b.append("\\n"); case '\r' -> b.append("\\r"); case '\t' -> b.append("\\t");
                default -> {if(c<32)b.append(String.format("\\u%04x",(int)c));else b.append(c);}
            }
        }
        return b.append('"').toString();
    }
    static String rows(Track[] arr,int limit){
        StringBuilder b=new StringBuilder("[");
        for(int i=0;i<Math.min(arr.length,limit);i++){
            Track t=arr[i];if(i>0)b.append(',');
            b.append("{\"title\":").append(quote(t.title())).append(",\"artist\":").append(quote(t.artist()))
             .append(",\"genre\":").append(quote(t.genre())).append(",\"durationMs\":").append(t.durationMs()).append('}');
        }
        return b.append(']').toString();
    }
    static boolean get(HttpExchange e)throws IOException{
        if(!e.getRequestMethod().equals("GET")){json(e,405,"{\"error\":\"Metode tidak didukung.\"}");return false;}return true;
    }
    static void json(HttpExchange e,int status,String body)throws IOException{send(e,status,"application/json; charset=utf-8",body.getBytes(StandardCharsets.UTF_8));}
    static void send(HttpExchange e,int status,String type,byte[] body)throws IOException{
        e.getResponseHeaders().set("Content-Type",type);
        e.getResponseHeaders().set("Cache-Control","no-store");
        e.getResponseHeaders().set("X-Content-Type-Options","nosniff");
        e.sendResponseHeaders(status,body.length);try(OutputStream out=e.getResponseBody()){out.write(body);}
    }
}
