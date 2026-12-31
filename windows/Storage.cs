using System;
using System.IO;
using System.Text;
using System.Linq;
using System.Security.Cryptography;
using System.Collections.Generic;
using System.Web.Script.Serialization;
using System.Threading;
namespace TransferSpace {
internal sealed class Profile {
 public string id {get;set;} public string name {get;set;} public string secret {get;set;}
 public string peerId {get;set;} public string peerAddress {get;set;}
 public string cloudUrl {get;set;} public string cloudUser {get;set;} public string cloudPassword {get;set;}
 public Profile Copy(){return (Profile)MemberwiseClone();}
}
internal static class Storage {
 public static readonly string Home=Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),"TransferSpace");
 static readonly string ProfileFile=Path.Combine(Home,"profile.bin");
 static readonly object gate=new object();
 static JavaScriptSerializer Json(){return new JavaScriptSerializer(){MaxJsonLength=65536};}
 public static Profile Load(){Directory.CreateDirectory(Home);if(!File.Exists(ProfileFile))return new Profile{id=Protocol.NewId(),name=Environment.MachineName,secret=Protocol.SecretText(Protocol.RandomBytes(32)),peerId="",peerAddress="",cloudUrl="",cloudUser="",cloudPassword=""};byte[] plain=ProtectedData.Unprotect(File.ReadAllBytes(ProfileFile),null,DataProtectionScope.CurrentUser);try{Profile p=Json().Deserialize<Profile>(Encoding.UTF8.GetString(plain));if(!Protocol.Id(p.id))throw new InvalidDataException("设备资料损坏");Protocol.Secret(p.secret);return p;}finally{Array.Clear(plain,0,plain.Length);}}
 public static void Save(Profile profile){Directory.CreateDirectory(Home);byte[] data=Encoding.UTF8.GetBytes(Json().Serialize(profile));try{byte[] cipher=ProtectedData.Protect(data,null,DataProtectionScope.CurrentUser);lock(gate){string tmp=ProfileFile+"."+Protocol.NewId()+".tmp";File.WriteAllBytes(tmp,cipher);if(File.Exists(ProfileFile))File.Replace(tmp,ProfileFile,null);else File.Move(tmp,ProfileFile);}}finally{Array.Clear(data,0,data.Length);}}
 public static string Temporary(string room){string d=Path.Combine(Home,"outbox",room);Directory.CreateDirectory(d);return Path.Combine(d,Protocol.NewId()+".tmp");}
}
internal sealed class Received {
 public Meta meta;public string dir;public string payload{get{return Path.Combine(dir,"payload.bin");}}public DateTime time;
 public override string ToString(){return (meta.type=="text"?"消息 · ":"文件 · ")+meta.sender+" · "+(meta.type=="file"?meta.name:Preview())+"  "+time.ToString("HH:mm");}
 public string Preview(){try{string t=Protocol.Utf8Text(File.ReadAllBytes(payload));return t.Replace("\r"," ").Replace("\n"," ").Substring(0,Math.Min(40,t.Length));}catch{return "消息";}}
}
internal sealed class Inbox {
 readonly string root,seen,staging;readonly object gate=new object();readonly byte[] secret;readonly string localId;volatile string trustedPeer;
 public event Action Changed;
 public Inbox(Profile p){secret=Protocol.Secret(p.secret);localId=p.id;trustedPeer=p.peerId??"";root=Path.Combine(Storage.Home,"inbox",Protocol.Room(secret),localId);seen=Path.Combine(root,"seen");staging=Path.Combine(root,"staging");Directory.CreateDirectory(root);Directory.CreateDirectory(seen);Directory.CreateDirectory(staging);foreach(string d in Directory.EnumerateDirectories(staging)){if(Protocol.Id(Path.GetFileName(d))&&Directory.GetCreationTimeUtc(d)<DateTime.UtcNow.AddDays(-1))try{Directory.Delete(d,true);}catch{}}}
 public void SetPeer(string peer){trustedPeer=peer??"";}
 public List<Received> List(){lock(gate){List<Received> all=new List<Received>();foreach(string d in Directory.EnumerateDirectories(root)){string id=Path.GetFileName(d);if(!Protocol.Id(id))continue;try{Meta m=Protocol.Parse(File.ReadAllBytes(Path.Combine(d,"meta.json")));if(m.id!=id||m.to!=localId||!File.Exists(Path.Combine(d,"payload.bin")))continue;all.Add(new Received{meta=m,dir=d,time=Directory.GetCreationTime(d)});}catch{}}return all.OrderByDescending(x=>x.time).ToList();}}
 public bool Known(string id){if(!Protocol.Id(id))return false;lock(gate)return Directory.Exists(Path.Combine(root,id))||File.Exists(Path.Combine(seen,id));}
 public Received Receive(Stream stream,string expectedId,Action<long> progress){lock(gate){string temp=null;FileStream output=null;Meta parsed=null;try{Meta m=Protocol.Decode(stream,secret,localId,meta=>{if(!Protocol.Id(trustedPeer)||meta.from!=trustedPeer)throw new InvalidDataException("消息来自未配对设备");if(expectedId!=null&&meta.id!=expectedId)throw new InvalidDataException("云端消息名和标识不一致");if(Known(meta.id))throw new DuplicateException();List<Received> pending=List();if(pending.Count>=100||pending.Sum(x=>x.meta.size)+meta.size>2L*1024*1024*1024)throw new InvalidDataException("收件箱已满，请先处理文件");temp=Path.Combine(staging,Protocol.NewId());Directory.CreateDirectory(temp);parsed=meta;output=new FileStream(Path.Combine(temp,"payload.bin"),FileMode.CreateNew,FileAccess.Write,FileShare.None);return output;},progress);output.Flush(true);output.Dispose();output=null;if(m.from!=trustedPeer)throw new InvalidDataException("接收期间配对设备发生变化");if(m.type=="text")Protocol.Utf8Text(File.ReadAllBytes(Path.Combine(temp,"payload.bin")));File.WriteAllText(Path.Combine(temp,"meta.json"),Protocol.Json(m),new UTF8Encoding(false));string dest=Path.Combine(root,m.id);Directory.Move(temp,dest);temp=null;Mark(m.id);Received r=new Received{meta=m,dir=dest,time=DateTime.Now};if(Changed!=null)Changed();return r;}finally{if(output!=null)output.Dispose();if(temp!=null&&Directory.Exists(temp)){try{Directory.Delete(temp,true);}catch{}}}}}
 void Mark(string id){string f=Path.Combine(seen,id);try{using(FileStream s=new FileStream(f,FileMode.CreateNew,FileAccess.Write,FileShare.None)){s.WriteByte(1);s.Flush(true);}}catch(IOException){if(!File.Exists(f))throw;}}
 public void Dismiss(Received r){lock(gate){if(!Protocol.Id(r.meta.id)||Path.GetFullPath(r.dir)!=Path.Combine(root,r.meta.id))throw new InvalidDataException("收件箱标识无效");Mark(r.meta.id);Directory.Delete(r.dir,true);}if(Changed!=null)Changed();}
 public void SaveFile(Received r,string target){if(r.meta.type!="file")throw new InvalidOperationException();Protocol.SafeName(Path.GetFileName(target));lock(gate){if(!Protocol.Id(r.meta.id)||Path.GetFullPath(r.dir)!=Path.Combine(root,r.meta.id))throw new InvalidDataException("收件箱标识无效");byte[] first;using(SHA256 sha=SHA256.Create())using(FileStream input=File.OpenRead(r.payload))first=sha.ComputeHash(input);bool created=false;try{using(FileStream source=File.OpenRead(r.payload))using(FileStream dest=new FileStream(target,FileMode.CreateNew,FileAccess.Write,FileShare.None)){created=true;source.CopyTo(dest,65536);dest.Flush(true);}byte[] second;using(SHA256 sha=SHA256.Create())using(FileStream input=File.OpenRead(target))second=sha.ComputeHash(input);if(!first.SequenceEqual(second)||new FileInfo(target).Length!=r.meta.size)throw new IOException("文件校验失败");}catch{if(created)try{File.Delete(target);}catch{}throw;}}}
}
internal sealed class DuplicateException : IOException {public DuplicateException():base("消息已接收"){}}
internal sealed class Limited : Stream {
 readonly Stream inner;long remain;readonly bool exact;public Limited(Stream input,long count,bool strict){inner=input;remain=count;exact=strict;}
 public override int Read(byte[] b,int off,int n){if(remain<=0){if(!exact&&inner.ReadByte()!=-1)throw new IOException("数据超过安全上限");return 0;}int request=(int)Math.Min(n,remain);int actual=inner.Read(b,off,request);if(actual<=0&&exact&&remain>0)throw new EndOfStreamException("传输提前结束");remain-=actual;return actual;}
 public override bool CanRead{get{return true;}}public override bool CanSeek{get{return false;}}public override bool CanWrite{get{return false;}}public override long Length{get{throw new NotSupportedException();}}public override long Position{get{throw new NotSupportedException();}set{throw new NotSupportedException();}}
 public override void Flush(){}public override long Seek(long o,SeekOrigin x){throw new NotSupportedException();}public override void SetLength(long x){throw new NotSupportedException();}public override void Write(byte[] b,int o,int n){throw new NotSupportedException();}
}
}
