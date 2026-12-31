package com.xz1.transferspace;
import android.content.*;
import android.security.keystore.*;
import android.util.Base64;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.net.URI;
/** Device-local Android Keystore AES-GCM; binding includes exact address and username. */
final class Secrets {
 private static final String ALIAS="transferspace-dav-v1";
 final SharedPreferences p;Secrets(Context c){p=c.getSharedPreferences("private-dav",Context.MODE_PRIVATE);}
 static final class Config {final URI root;final String user,password;Config(URI r,String u,String pw){root=r;user=u;password=pw;}}
 String url(){return p.getString("url","");}String user(){return p.getString("user","");}
 boolean saved(){return !p.getString("cipher","").isEmpty();}
 static byte[] aad(String u,String user){return (u.length()+":"+u+user).getBytes(StandardCharsets.UTF_8);}
 SecretKey key(boolean create)throws Exception{
  KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
  if(ks.containsAlias(ALIAS)){KeyStore.Entry e=ks.getEntry(ALIAS,null);if(!(e instanceof KeyStore.SecretKeyEntry))throw new IllegalStateException("加密密钥无效");return ((KeyStore.SecretKeyEntry)e).getSecretKey();}
  if(!create)throw new IllegalStateException("加密密钥不可用");
  KeyGenerator kg=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");kg.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setRandomizedEncryptionRequired(true).build());return kg.generateKey();
 }
 Config read()throws Exception{
  String u=url(),name=user(),cipher=p.getString("cipher",""),iv=p.getString("iv","");
  if(cipher.isEmpty()||iv.isEmpty())return null;URI root=DavAddress.collection(u);if(!DavAddress.user(name))throw new IllegalStateException("账号无效");
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,key(false),new GCMParameterSpec(128,Base64.decode(iv,Base64.NO_WRAP)));c.updateAAD(aad(u,name));
  String pw=new String(c.doFinal(Base64.decode(cipher,Base64.NO_WRAP)),StandardCharsets.UTF_8);if(!DavAddress.password(pw))throw new IllegalStateException("密码无效");return new Config(root,name,pw);
 }
 void save(String raw,String name,String password)throws Exception{
  URI root=DavAddress.collection(raw);String u=root.toString();if(!DavAddress.user(name))throw new IllegalArgumentException("请输入有效 WebDAV 账号");
  if(password.isEmpty()){Config old=read();if(old==null||!old.root.toString().equals(u)||!old.user.equals(name))throw new IllegalArgumentException("新地址或账号需要输入密码");password=old.password;}
  if(!DavAddress.password(password))throw new IllegalArgumentException("请输入有效密码");
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key(true));c.updateAAD(aad(u,name));byte[] enc=c.doFinal(password.getBytes(StandardCharsets.UTF_8));
  if(!p.edit().putString("url",u).putString("user",name).putString("cipher",Base64.encodeToString(enc,Base64.NO_WRAP)).putString("iv",Base64.encodeToString(c.getIV(),Base64.NO_WRAP)).commit())throw new IllegalStateException("无法保存连接");
 }
 boolean clear(){return p.edit().clear().commit();}
}
