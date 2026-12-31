using System;
using System.IO;
using System.Text;
using System.Security.Cryptography;
using System.Runtime.InteropServices;
using System.Collections.Generic;
using System.Web.Script.Serialization;
using System.Globalization;
using System.Text.RegularExpressions;

namespace TransferSpace {
internal sealed class Gcm : IDisposable {
 [StructLayout(LayoutKind.Sequential)] struct Auth {
  public int cbSize,dwInfoVersion;
  public IntPtr pbNonce; public int cbNonce;
  public IntPtr pbAuthData; public int cbAuthData;
  public IntPtr pbTag; public int cbTag;
  public IntPtr pbMacContext; public int cbMacContext,cbAAD;
  public long cbData; public int dwFlags;
 }
 [DllImport("bcrypt.dll",CharSet=CharSet.Unicode)] static extern int BCryptOpenAlgorithmProvider(out IntPtr h,string id,string impl,int flags);
 [DllImport("bcrypt.dll",CharSet=CharSet.Unicode)] static extern int BCryptSetProperty(IntPtr h,string name,byte[] value,int len,int flags);
 [DllImport("bcrypt.dll",CharSet=CharSet.Unicode)] static extern int BCryptGetProperty(IntPtr h,string name,byte[] value,int len,out int got,int flags);
 [DllImport("bcrypt.dll")] static extern int BCryptGenerateSymmetricKey(IntPtr alg,out IntPtr key,IntPtr keyObj,int objLen,byte[] secret,int secretLen,int flags);
 [DllImport("bcrypt.dll")] static extern int BCryptDestroyKey(IntPtr h);
 [DllImport("bcrypt.dll")] static extern int BCryptCloseAlgorithmProvider(IntPtr h,int flags);
 [DllImport("bcrypt.dll")] static extern int BCryptEncrypt(IntPtr h,byte[] input,int n,ref Auth auth,IntPtr iv,int ivLen,byte[] output,int capacity,out int written,int flags);
 [DllImport("bcrypt.dll")] static extern int BCryptDecrypt(IntPtr h,byte[] input,int n,ref Auth auth,IntPtr iv,int ivLen,byte[] output,int capacity,out int written,int flags);
 IntPtr algorithm,key,keyObject;
 static void Check(int status){if(status!=0)throw new CryptographicException("AES-GCM operation failed (0x"+unchecked((uint)status).ToString("X8")+")");}
 public Gcm(byte[] secret){try {Check(BCryptOpenAlgorithmProvider(out algorithm,"AES",null,0));byte[] mode=Encoding.Unicode.GetBytes("ChainingModeGCM\0");Check(BCryptSetProperty(algorithm,"ChainingMode",mode,mode.Length,0));byte[] size=new byte[4];int got;Check(BCryptGetProperty(algorithm,"ObjectLength",size,4,out got,0));int length=BitConverter.ToInt32(size,0);if(length<=0||length>1048576)throw new CryptographicException("Invalid CNG key length");keyObject=Marshal.AllocHGlobal(length);Check(BCryptGenerateSymmetricKey(algorithm,out key,keyObject,length,secret,secret.Length,0));}catch{Dispose();throw;}}
 public byte[] Crypt(bool encrypt,byte[] input,byte[] nonce,byte[] aad,byte[] tag) {
  if(nonce.Length!=12||tag.Length!=16)throw new ArgumentException("Invalid AEAD parameters");byte[] b=input.Length==0?new byte[1]:input;byte[] output=new byte[Math.Max(1,input.Length)];
  GCHandle hn=GCHandle.Alloc(nonce,GCHandleType.Pinned),ha=GCHandle.Alloc(aad,GCHandleType.Pinned),ht=GCHandle.Alloc(tag,GCHandleType.Pinned);
  try{Auth auth=new Auth();auth.cbSize=Marshal.SizeOf(typeof(Auth));auth.dwInfoVersion=1;auth.pbNonce=hn.AddrOfPinnedObject();auth.cbNonce=nonce.Length;auth.pbAuthData=ha.AddrOfPinnedObject();auth.cbAuthData=aad.Length;auth.pbTag=ht.AddrOfPinnedObject();auth.cbTag=tag.Length;int n;int status=encrypt?BCryptEncrypt(key,b,input.Length,ref auth,IntPtr.Zero,0,output,output.Length,out n,0):BCryptDecrypt(key,b,input.Length,ref auth,IntPtr.Zero,0,output,output.Length,out n,0);Check(status);if(n!=input.Length)throw new CryptographicException("Unexpected record size");if(n==0)return new byte[0];return output;}finally{ht.Free();ha.Free();hn.Free();}
 }
 public void Dispose(){if(key!=IntPtr.Zero){BCryptDestroyKey(key);key=IntPtr.Zero;}if(keyObject!=IntPtr.Zero){Marshal.FreeHGlobal(keyObject);keyObject=IntPtr.Zero;}if(algorithm!=IntPtr.Zero){BCryptCloseAlgorithmProvider(algorithm,0);algorithm=IntPtr.Zero;}}
}
internal sealed class Meta {
 public string id {get;set;} public string from {get;set;} public string to {get;set;} public string type {get;set;} public string name {get;set;} public string mime {get;set;} public long size {get;set;} public string sender {get;set;}
}
internal static class Protocol {
 public const int Chunk=65536, MetaMax=4096;public const long FileMax=512L*1024*1024,WireMax=FileMax+((FileMax+Chunk-1)/Chunk)*20+MetaMax+60;
 static readonly byte[] Magic=Encoding.ASCII.GetBytes("TS01");
 static readonly UTF8Encoding StrictUtf8=new UTF8Encoding(false,true);
 static readonly Regex Identity=new Regex("^[0-9a-f]{32}$",RegexOptions.CultureInvariant);
 public static byte[] RandomBytes(int count){byte[] data=new byte[count];using(var rng=RandomNumberGenerator.Create())rng.GetBytes(data);return data;}
 public static string Hex(byte[] b){StringBuilder s=new StringBuilder(b.Length*2);foreach(byte x in b)s.Append(x.ToString("x2"));return s.ToString();}
 public static byte[] Unhex(string x){if(!Id(x))throw new InvalidDataException("设备或消息 ID 无效");byte[] b=new byte[16];for(int i=0;i<b.Length;i++)b[i]=byte.Parse(x.Substring(i*2,2),NumberStyles.HexNumber,CultureInfo.InvariantCulture);return b;}
 public static bool Id(string x){return x!=null&&Identity.IsMatch(x);}
 public static string NewId(){return Hex(RandomBytes(16));}
 public static string SecretText(byte[] secret){if(secret.Length!=32)throw new ArgumentException();return Convert.ToBase64String(secret).TrimEnd('=').Replace('+','-').Replace('/','_');}
 public static byte[] Secret(string text){if(text==null||!Regex.IsMatch(text,"^[A-Za-z0-9_-]{43}$"))throw new InvalidDataException("配对密钥须为 43 位 Base64URL");byte[] b=Convert.FromBase64String(text.Replace('-','+').Replace('_','/')+"=");if(b.Length!=32||SecretText(b)!=text)throw new InvalidDataException("配对密钥无效");return b;}
 public static string Room(byte[] secret){using(SHA256 sha=SHA256.Create()){byte[] sum=sha.ComputeHash(secret);byte[] id=new byte[16];Array.Copy(sum,id,16);return Hex(id);}}
 static byte[] Hmac(byte[] key,byte[] msg){using(HMACSHA256 h=new HMACSHA256(key))return h.ComputeHash(msg);}
 static byte[] Join(params byte[][] arrays){int len=0;foreach(byte[] b in arrays)len+=b.Length;byte[] result=new byte[len];int at=0;foreach(byte[] b in arrays){Buffer.BlockCopy(b,0,result,at,b.Length);at+=b.Length;}return result;}
 static byte[] U32(int n){return new byte[]{(byte)(n>>24),(byte)(n>>16),(byte)(n>>8),(byte)n};}
 static byte[] U64(long n){byte[] b=new byte[8];for(int i=7;i>=0;i--){b[i]=(byte)n;n>>=8;}return b;}
 static int ReadLength(Stream s){byte[] b=ReadExact(s,4);uint v=((uint)b[0]<<24)|((uint)b[1]<<16)|((uint)b[2]<<8)|b[3];if(v>Chunk)throw new InvalidDataException("加密记录过大");return (int)v;}
 public static byte[] ReadExact(Stream s,int n){byte[] b=new byte[n];int pos=0;while(pos<n){int got=s.Read(b,pos,n-pos);if(got<=0)throw new EndOfStreamException("消息不完整");pos+=got;}return b;}
 static byte[] Key(byte[] secret,byte[] salt){byte[] prk=Hmac(salt,secret);try{return Hmac(prk,Join(Encoding.ASCII.GetBytes("TransferSpace v1"),new byte[]{1}));}finally{Array.Clear(prk,0,prk.Length);}}
 static void WriteFrame(Stream writer,Gcm g,byte[] header,long index,byte[] plain){byte[] length=U32(plain.Length),i=U64(index),tag=new byte[16];byte[] result=g.Crypt(true,plain,Join(new byte[4],i),Join(header,i,length),tag);writer.Write(length,0,4);writer.Write(result,0,result.Length);writer.Write(tag,0,16);}
 static byte[] ReadFrame(Stream reader,Gcm g,byte[] header,long index,int expected,int max){int len=ReadLength(reader);if(len>max||(expected>=0&&len!=expected))throw new InvalidDataException("加密记录长度不符");byte[] data=ReadExact(reader,len),tag=ReadExact(reader,16),i=U64(index);return g.Crypt(false,data,Join(new byte[4],i),Join(header,i,U32(len)),tag);}
 public static string SafeName(string name){if(String.IsNullOrEmpty(name)||name.Length>240||name=="."||name==".."||name.Trim()!=name||name.EndsWith(".")||name.IndexOfAny(new char[]{'/','\\',':','<','>','"','|','?','*','\0'})>=0)throw new InvalidDataException("文件名不安全");foreach(char c in name)if(Char.IsControl(c))throw new InvalidDataException("文件名包含控制符");string stem=name.Split('.')[0].ToUpperInvariant();if(stem=="CON"||stem=="PRN"||stem=="AUX"||stem=="NUL"||Regex.IsMatch(stem,"^(COM|LPT)[1-9]$"))throw new InvalidDataException("Windows 保留文件名");return name;}
 public static void Validate(Meta m){if(m==null||!Id(m.id)||!Id(m.from)||!Id(m.to)||m.from==m.to||m.sender==null||m.sender.Length==0||m.sender.Length>80)throw new InvalidDataException("消息身份不正确");foreach(char c in m.sender)if(Char.IsControl(c))throw new InvalidDataException("设备名无效");if(m.type!="text"&&m.type!="file")throw new InvalidDataException("未知消息类型");if(m.size<0||m.size>(m.type=="text"?Chunk:FileMax))throw new InvalidDataException("消息大小超出限制");if(m.mime==null||m.mime.Length>200)throw new InvalidDataException("文件类型无效");if(m.type=="file")SafeName(m.name);else if(m.name==null||m.name.Length>240)throw new InvalidDataException("消息名称无效");}
 public static string Json(Meta m){return new JavaScriptSerializer(){MaxJsonLength=MetaMax}.Serialize(m);}
 public static Meta Parse(byte[] data){if(data.Length==0||data.Length>MetaMax)throw new InvalidDataException("消息头无效");Meta m=new JavaScriptSerializer(){MaxJsonLength=MetaMax}.Deserialize<Meta>(StrictUtf8.GetString(data));Validate(m);return m;}
 public static void Encode(Stream output,Stream input,Meta m,byte[] secret,Action<long> progress){Validate(m);byte[] json=StrictUtf8.GetBytes(Json(m));if(json.Length>MetaMax)throw new InvalidDataException("消息头过大");byte[] salt=Unhex(m.id),header=Join(Magic,salt),key=Key(secret,salt);try{using(Gcm g=new Gcm(key)){output.Write(header,0,header.Length);WriteFrame(output,g,header,0,json);long remaining=m.size,index=1,done=0;while(remaining>0){int count=(int)Math.Min(Chunk,remaining);byte[] data=ReadExact(input,count);WriteFrame(output,g,header,index++,data);remaining-=count;done+=count;if(progress!=null)progress(done);}if(input.ReadByte()!=-1)throw new InvalidDataException("文件传输期间大小改变");WriteFrame(output,g,header,index,new byte[0]);}}finally{Array.Clear(key,0,key.Length);}}
 // Metadata is authenticated before invoking target; returned stream is owned by caller.
 public static Meta Decode(Stream input,byte[] secret,string localId,Func<Meta,Stream> target,Action<long> progress){byte[] header=ReadExact(input,20);for(int i=0;i<4;i++)if(header[i]!=Magic[i])throw new InvalidDataException("协议版本不兼容");byte[] salt=new byte[16];Buffer.BlockCopy(header,4,salt,0,16);byte[] key=Key(secret,salt);try{using(Gcm g=new Gcm(key)){Meta m=Parse(ReadFrame(input,g,header,0,-1,MetaMax));if(m.id!=Hex(salt)||m.to!=localId)throw new InvalidDataException("消息接收者或标识不匹配");Stream output=target(m);long remaining=m.size,index=1,done=0;while(remaining>0){int count=(int)Math.Min(Chunk,remaining);byte[] data=ReadFrame(input,g,header,index++,count,Chunk);output.Write(data,0,data.Length);remaining-=data.Length;done+=data.Length;if(progress!=null)progress(done);}ReadFrame(input,g,header,index,0,0);if(input.ReadByte()!=-1)throw new InvalidDataException("消息有多余数据");output.Flush();return m;}}finally{Array.Clear(key,0,key.Length);}}
 public static string Utf8Text(byte[] data){return StrictUtf8.GetString(data);}
}
}
