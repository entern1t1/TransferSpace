package com.xz1.transferspace;
import android.content.*;import org.json.*;import java.io.*;import java.nio.charset.StandardCharsets;import java.util.*;
final class Inbox{
 final File dir;final SharedPreferences prefs;Inbox(Context c){dir=new File(c.getFilesDir(),"inbox");dir.mkdirs();prefs=c.getSharedPreferences("seen",0);}
 static final class Item{Envelope.Meta meta;File data;boolean outgoing;Item(Envelope.Meta m,File f,boolean o){meta=m;data=f;outgoing=o;}}
 synchronized boolean receive(InputStream in,byte[] key,String local,String peer,String expected)throws Exception{
  Envelope.Reader r=new Envelope.Reader(in,key,local,peer);Envelope.Meta m=r.meta;
  if(expected!=null&&!m.id.equals(expected))throw new IOException("envelope filename mismatch");
  if(prefs.contains(m.id)||new File(dir,m.id+".json").exists()){r.read(new OutputStream(){public void write(int b){}public void write(byte[] b,int o,int l){}});return false;}
  long used=0;File[] existing=dir.listFiles();if(existing==null)throw new IOException("收件箱不可读");for(File f:existing)if(f.isFile())used+=f.length();if(existing.length>=2000||used+m.size>1024L*1024*1024||dir.getUsableSpace()<m.size+8L*1024*1024)throw new IOException("收件箱空间不足");
  File tmp=new File(dir,m.id+".tmp"),dst=new File(dir,m.id+".data");try{
   try(FileOutputStream out=new FileOutputStream(tmp)){r.read(out);out.getFD().sync();}
   if(!tmp.renameTo(dst))throw new IOException("保存失败");record(m,false);return true;
  }catch(Exception e){tmp.delete();dst.delete();throw e;}
 }
 synchronized void record(Envelope.Meta m,boolean out)throws Exception{
  JSONObject o=new JSONObject(new String(m.json(),StandardCharsets.UTF_8));o.put("outgoing",out);o.put("time",System.currentTimeMillis());
  android.util.AtomicFile atomic=new android.util.AtomicFile(new File(dir,m.id+".json"));FileOutputStream f=atomic.startWrite();try{f.write(o.toString().getBytes(StandardCharsets.UTF_8));atomic.finishWrite(f);}catch(Exception e){atomic.failWrite(f);throw e;}
  if(!prefs.edit().putBoolean(m.id,true).commit())throw new IOException("历史记录保存失败");
 }
 synchronized ArrayList<Item> items(String peer){ArrayList<Item> out=new ArrayList<>();File[] a=dir.listFiles((f,n)->n.matches("[a-f0-9]{32}[.]json"));if(a==null)return out;Arrays.sort(a,(x,y)->Long.compare(y.lastModified(),x.lastModified()));for(File f:a){try{
  byte[] b=readSmall(f,8192);JSONObject o=new JSONObject(new String(b,StandardCharsets.UTF_8));Envelope.Meta m=Envelope.Meta.parse(b);if(peer.isEmpty()||m.from.equals(peer)||m.to.equals(peer))out.add(new Item(m,new File(dir,m.id+".data"),o.optBoolean("outgoing")));
 }catch(Exception ignored){}}return out;}
 static byte[] readSmall(File f,int cap)throws Exception{if(f.length()>cap)throw new IOException("file too large");try(InputStream in=new FileInputStream(f)){ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1){if(out.size()+n>cap)throw new IOException("file too large");out.write(b,0,n);}return out.toByteArray();}}
 synchronized void remove(Item i){new File(dir,i.meta.id+".json").delete();i.data.delete();/* replay marker retained */}
}
