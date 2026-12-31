package com.xz1.transferspace;
import org.json.*;
import java.io.*;
import java.nio.*;
import java.nio.charset.*;
import java.security.*;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.*;
final class Envelope {
 static final long MAX_FILE=512L*1024*1024, MAX_WIRE=MAX_FILE+2000000;
 static final int BLOCK=65536, META=4096; static final byte[] MAGIC={84,83,48,49};
 static final SecureRandom RAND=new SecureRandom();
 static byte[] bytes(int n){byte[] b=new byte[n];RAND.nextBytes(b);return b;}
 static String hex(byte[] b){StringBuilder s=new StringBuilder();for(byte a:b)s.append(String.format(Locale.ROOT,"%02x",a&255));return s.toString();}
 static boolean id(String x){return x!=null&&x.matches("[0-9a-f]{32}");}
 static byte[] unhex(String s){if(!id(s))throw new IllegalArgumentException("无效 ID");byte[] a=new byte[16];for(int i=0;i<16;i++)a[i]=(byte)Integer.parseInt(s.substring(i*2,i*2+2),16);return a;}
 static String id(){return hex(bytes(16));}
 static String room(byte[] secret)throws Exception{return hex(Arrays.copyOf(MessageDigest.getInstance("SHA-256").digest(secret),16));}
 static String token(byte[] secret){return java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(secret);}
 static byte[] secret(String s){if(s==null||!s.matches("[A-Za-z0-9_-]{43}"))throw new IllegalArgumentException("配对密钥必须是 43 位随机密钥");byte[] b=java.util.Base64.getUrlDecoder().decode(s);if(b.length!=32||!token(b).equals(s))throw new IllegalArgumentException("无效密钥");return b;}
 static String clean(String s){if(s==null)return "file";StringBuilder b=new StringBuilder();for(char c:s.toCharArray()){if(c<32||c==127||"\\/:*?\"<>|".indexOf(c)>=0)b.append('_');else b.append(c);}s=b.toString().trim();if(s.length()>240)s=s.substring(0,240);while(s.endsWith("."))s=s.substring(0,s.length()-1);String stem=s.split("[.]",2)[0].toUpperCase(Locale.ROOT);if(stem.matches("CON|PRN|AUX|NUL|COM[1-9]|LPT[1-9]"))s="_"+s;if(s.isEmpty()||s.equals(".")||s.equals(".."))return "file";return s;}
 static final class Meta {
  final String id,from,to,type,name,mime,sender; final long size;
  Meta(String i,String f,String t,String ty,String n,String mt,long sz,String se){
   if(!Envelope.id(i)||!Envelope.id(f)||!Envelope.id(t)||f.equals(t)||(!ty.equals("text")&&!ty.equals("file"))||sz<0||sz>(ty.equals("text")?BLOCK:MAX_FILE)||!clean(n).equals(n)||mt==null||mt.length()>200||se==null||se.isEmpty()||se.length()>80)throw new IllegalArgumentException("无效消息信息");
   id=i;from=f;to=t;type=ty;name=n;mime=mt;size=sz;sender=se;
  }
  byte[] json()throws Exception{return new JSONObject().put("id",id).put("from",from).put("to",to).put("type",type).put("name",name).put("mime",mime).put("size",size).put("sender",sender).toString().getBytes(StandardCharsets.UTF_8);}
  static Meta parse(byte[] data)throws Exception{String s=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(data)).toString();JSONObject j=new JSONObject(s);Object sz=j.get("size");if(!(sz instanceof Number)||((Number)sz).doubleValue()!=((Number)sz).longValue())throw new IOException("invalid size");return new Meta(j.getString("id"),j.getString("from"),j.getString("to"),j.getString("type"),j.getString("name"),j.getString("mime"),j.getLong("size"),j.getString("sender"));}
 }
 static byte[] header(String id){return ByteBuffer.allocate(20).put(MAGIC).put(unhex(id)).array();}
 static byte[] key(byte[] secret,byte[] h)throws Exception{if(secret.length!=32)throw new IOException("invalid secret");Mac m=Mac.getInstance("HmacSHA256");m.init(new SecretKeySpec(Arrays.copyOfRange(h,4,20),"HmacSHA256"));byte[] prk=m.doFinal(secret);m.init(new SecretKeySpec(prk,"HmacSHA256"));m.update("TransferSpace v1".getBytes(StandardCharsets.US_ASCII));return m.doFinal(new byte[]{1});}
 static byte[] crypt(boolean encrypt,byte[] k,byte[] h,long index,int length,byte[] input)throws Exception{
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(encrypt?Cipher.ENCRYPT_MODE:Cipher.DECRYPT_MODE,new SecretKeySpec(k,"AES"),new GCMParameterSpec(128,ByteBuffer.allocate(12).putInt(0).putLong(index).array()));c.updateAAD(ByteBuffer.allocate(32).put(h).putLong(index).putInt(length).array());return c.doFinal(input);
 }
 static void wr(DataOutputStream out,byte[] key,byte[] h,long idx,byte[] plain)throws Exception{out.writeInt(plain.length);out.write(crypt(true,key,h,idx,plain.length,plain));}
 static byte[] rd(DataInputStream in,byte[] key,byte[] h,long idx,int expected,int max)throws Exception{int n=in.readInt();if(n<0||n>max||(expected>=0&&n!=expected))throw new IOException("invalid record length");byte[] b=new byte[n+16];in.readFully(b);return crypt(false,key,h,idx,n,b);}
 static void encode(OutputStream raw,InputStream payload,Meta m,byte[] secret)throws Exception{
  DataOutputStream out=new DataOutputStream(new BufferedOutputStream(raw));byte[] h=header(m.id),k=key(secret,h),md=m.json();if(md.length>META)throw new IOException("metadata too long");out.write(h);wr(out,k,h,0,md);DataInputStream in=new DataInputStream(payload);long remain=m.size,idx=1;while(remain>0){int n=(int)Math.min(BLOCK,remain);byte[] b=new byte[n];in.readFully(b);wr(out,k,h,idx++,b);remain-=n;}if(in.read()!=-1)throw new IOException("payload size changed");wr(out,k,h,idx,new byte[0]);out.flush();
 }
 static final class Reader {
  final DataInputStream in;final byte[] h,k;final Meta meta;
  Reader(InputStream raw,byte[] secret,String local,String expectedPeer)throws Exception{
   in=new DataInputStream(new BufferedInputStream(raw));h=new byte[20];in.readFully(h);if(!Arrays.equals(Arrays.copyOf(h,4),MAGIC))throw new IOException("invalid magic");k=key(secret,h);meta=Meta.parse(rd(in,k,h,0,-1,META));
   if(!meta.id.equals(hex(Arrays.copyOfRange(h,4,20)))||!meta.to.equals(local)||!meta.from.equals(expectedPeer))throw new IOException("peer mismatch");
  }
  void read(OutputStream out)throws Exception{long rem=meta.size,idx=1;while(rem>0){int n=(int)Math.min(BLOCK,rem);out.write(rd(in,k,h,idx++,n,BLOCK));rem-=n;}rd(in,k,h,idx,0,0);if(in.read()!=-1)throw new IOException("trailing data");out.flush();}
 }
 static long wireSize(Meta m)throws Exception{return 20+20+m.json().length+m.size+20*((m.size+BLOCK-1)/BLOCK)+20;}
}
