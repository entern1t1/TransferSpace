package com.xz1.transferspace;
import okhttp3.*;
import okio.BufferedSink;
import java.io.*;
import java.util.function.LongConsumer;
/** Counter-only body; preserves the exact already encrypted bytes and known length. */
final class WireProgress extends RequestBody {
 final File file;final long length;final LongConsumer progress;
 WireProgress(File file,LongConsumer progress){this.file=file;length=file.length();this.progress=progress;}
 @Override public MediaType contentType(){return MediaType.parse("application/octet-stream");}
 @Override public long contentLength(){return length;} @Override public boolean isOneShot(){return true;}
 @Override public void writeTo(BufferedSink sink)throws IOException{long count=0;try(InputStream in=new FileInputStream(file)){byte[] buf=new byte[65536];int n;while((n=in.read(buf))!=-1){count+=n;if(count>length)throw new IOException("加密包长度变化");sink.write(buf,0,n);if(progress!=null)progress.accept(count);}}if(count!=length)throw new EOFException("加密包长度变化");}
}
