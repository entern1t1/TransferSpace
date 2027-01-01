package com.xz1.transferspace;
import okhttp3.*;import java.io.*;import java.net.*;import java.util.*;import java.util.concurrent.TimeUnit;import javax.xml.parsers.*;import org.w3c.dom.*;
final class Cloud{
 final Secrets.Config cfg;final String root;final OkHttpClient client;final byte[] secret;
 Cloud(Secrets.Config c,byte[] secret)throws Exception{if(c==null)throw new IOException("先配置 WebDAV");cfg=c;this.secret=secret;root=c.root.toString()+Envelope.room(secret)+"/";client=new OkHttpClient.Builder().followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false).connectTimeout(12,TimeUnit.SECONDS).readTimeout(45,TimeUnit.SECONDS).writeTimeout(60,TimeUnit.SECONDS).build();}
 Request.Builder req(String url){if(!url.startsWith(root)||!url.startsWith("https://"))throw new IllegalArgumentException("invalid cloud path");return new Request.Builder().url(url).header("Authorization",Credentials.basic(cfg.user,cfg.password,java.nio.charset.StandardCharsets.UTF_8));}
 boolean mkdir()throws Exception{try(Response r=client.newCall(req(root).method("MKCOL",null).build()).execute()){return r.code()==201||r.code()==405;}}
 void upload(File env,Envelope.Meta m)throws Exception{upload(env,m,null);} void upload(File env,Envelope.Meta m,java.util.function.LongConsumer progress)throws Exception{String u=root+m.to+"-"+m.id+".ts1";try(Response r=client.newCall(req(u).header("If-None-Match","*").put(new WireProgress(env,progress)).build()).execute()){if(r.code()!=201&&r.code()!=200&&r.code()!=204)throw new IOException("云端上传失败："+r.code());}}
 ArrayList<String> list(String local)throws Exception{
  byte[] body=("<?xml version=\"1.0\"?><d:propfind xmlns:d=\"DAV:\"><d:prop><d:resourcetype/></d:prop></d:propfind>").getBytes(java.nio.charset.StandardCharsets.UTF_8);
  byte[] xml;try(Response resp=client.newCall(req(root).header("Depth","1").method("PROPFIND",RequestBody.create(body,MediaType.parse("application/xml"))).build()).execute()){
   if(resp.code()!=207||resp.body()==null)throw new IOException("云端目录读取失败："+resp.code());try(InputStream in=resp.body().byteStream()){ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>2*1024*1024)throw new IOException("目录过大");out.write(b,0,n);}xml=out.toByteArray();}}
  String text=new String(xml,java.nio.charset.StandardCharsets.UTF_8);if(text.toUpperCase(Locale.ROOT).contains("<!DOCTYPE")||text.toUpperCase(Locale.ROOT).contains("<!ENTITY"))throw new IOException("不安全的目录响应");
  DocumentBuilderFactory f=DocumentBuilderFactory.newInstance();f.setNamespaceAware(true);f.setExpandEntityReferences(false);Document d=f.newDocumentBuilder().parse(new ByteArrayInputStream(xml));NodeList nodes=d.getElementsByTagNameNS("DAV:","href");ArrayList<String> out=new ArrayList<>();
  URI base=URI.create(root);for(int i=0;i<nodes.getLength();i++){try{URI a=base.resolve(nodes.item(i).getTextContent());if(!Objects.equals(a.getScheme(),base.getScheme())||!Objects.equals(a.getRawAuthority(),base.getRawAuthority())||a.getQuery()!=null||a.getFragment()!=null||!a.toString().startsWith(root))continue;String n=a.toString().substring(root.length());if(n.matches(local+"-[a-f0-9]{32}[.]ts1")&&!out.contains(n)){out.add(n);if(out.size()>1000)throw new IOException("收件目录过大");}}catch(IllegalArgumentException ignored){}}
  return out;
 }
 int receive(String local,String peer,Inbox inbox)throws Exception{int count=0;for(String n:list(local)){String id=n.substring(33,65);if(inbox.prefs.contains(id))continue;try(Response r=client.newCall(req(root+n).get().build()).execute()){if(!r.isSuccessful()||r.body()==null)continue;long bytes=r.body().contentLength();if(bytes<60||bytes>Envelope.MAX_WIRE)continue;try(InputStream in=r.body().byteStream()){if(inbox.receive(new Lan.Limited(in,bytes),secret,local,peer,id))count++;}}catch(javax.crypto.AEADBadTagException malformed){/* unauthenticated envelope ignored */}catch(IOException wrong){/* malformed or unrelated file ignored */}}
  return count;
 }
}
