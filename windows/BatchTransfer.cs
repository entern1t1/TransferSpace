using System;
using System.IO;
using System.Collections.Generic;
namespace TransferSpace {
internal static class BatchTransfer {
 public const int MaxItems=32;
 public sealed class Failure:Exception { public readonly bool attempted;public Failure(bool a,string detail):base(detail){attempted=a;} }
 public static string[] Selection(IEnumerable<string> values){var paths=new List<string>();var seen=new HashSet<string>(StringComparer.OrdinalIgnoreCase);foreach(string v in values){if(String.IsNullOrEmpty(v))throw new InvalidDataException("无效文件");string p=Path.GetFullPath(v);if(seen.Add(p))paths.Add(p);if(paths.Count>MaxItems)throw new InvalidDataException("一次最多 "+MaxItems+" 个文件");}if(paths.Count==0)throw new InvalidDataException("没有选择文件");return paths.ToArray();}
 public static Meta SendOne(Profile fixedProfile,string route,string file,Action<long,long,string> progress){
  bool attempted=false;string temp=null;try{
   FileInfo f=new FileInfo(file);if(!f.Exists)throw new IOException("文件不存在或不可读");Protocol.SafeName(f.Name);long size=f.Length;if(size>Protocol.FileMax)throw new IOException("单个文件最大 512 MiB");
   Meta m=new Meta{id=Protocol.NewId(),from=fixedProfile.id,to=fixedProfile.peerId,sender=fixedProfile.name,type="file",name=f.Name,mime="application/octet-stream",size=size};Protocol.Validate(m);
   byte[] key=Protocol.Secret(fixedProfile.secret);temp=Storage.Temporary(Protocol.Room(key));
   using(Stream i=File.OpenRead(f.FullName))using(FileStream o=new FileStream(temp,FileMode.CreateNew,FileAccess.Write,FileShare.None)){if(progress!=null)progress(0,size,"加密中");Protocol.Encode(o,i,m,key,n=>{if(progress!=null)progress(n,size,"加密中");});o.Flush(true);}
   long total=new FileInfo(temp).Length;if(progress!=null)progress(0,total,route=="lan"?"发送中":"上传中");
   Action<long> report=n=>{if(progress!=null)progress(n,total,route=="lan"?"发送中":"上传中");};
   if(route!="lan"&&route!="cloud")throw new InvalidOperationException("无效传输方式");
   attempted=true;if(route=="lan")Endpoint.DirectSend(fixedProfile.peerAddress,temp,report);else new Dav(fixedProfile).Upload(temp,m,report);
   if(progress!=null)progress(total,total,"本项完成");return m;
  }catch(Exception e){throw new Failure(attempted,e.Message);}finally{try{if(temp!=null&&File.Exists(temp))File.Delete(temp);}catch{}}
 }
}
}
