package com.xz1.transferspace;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import okio.Buffer;
public final class WireProgressTest {
 static int n;static void yes(boolean x){n++;if(!x)throw new AssertionError("check "+n);}
 public static void main(String[] args)throws Exception{
  Path f=Files.createTempFile("transfer-wire-fixture-",".bin");
  try{for(int len:new int[]{0,1,65536,65537,2097189}){byte[] b=new byte[len];for(int i=0;i<len;i++)b[i]=(byte)(i%253);Files.write(f,b);AtomicLong count=new AtomicLong();WireProgress body=new WireProgress(f.toFile(),v->{yes(v>count.get());count.set(v);});Buffer sink=new Buffer();body.writeTo(sink);yes(body.isOneShot());yes(body.contentLength()==len);yes(Arrays.equals(sink.readByteArray(),b));yes(count.get()==len);}
  Files.write(f,new byte[2]);WireProgress body=new WireProgress(f.toFile(),null);Files.write(f,new byte[1]);try{body.writeTo(new Buffer());throw new AssertionError("expected length error");}catch(EOFException expected){n++;}
  }finally{Files.deleteIfExists(f);}System.out.println(n+" exact encrypted wire byte/count/one-shot tests passed");
 }
}
