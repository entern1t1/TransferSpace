package com.xz1.transferspace;
import android.content.*;import android.security.keystore.*;import android.util.Base64;import javax.crypto.*;import javax.crypto.spec.*;import java.nio.charset.StandardCharsets;import java.security.KeyStore;
final class RoomSecrets{
 final SharedPreferences p;static final String ALIAS="transferspace-room-v1";RoomSecrets(Context c){p=c.getSharedPreferences("room",0);}
 SecretKey key(boolean create)throws Exception{KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);if(ks.containsAlias(ALIAS))return ((KeyStore.SecretKeyEntry)ks.getEntry(ALIAS,null)).getSecretKey();if(!create)throw new IllegalStateException("密钥不可用");KeyGenerator g=KeyGenerator.getInstance("AES","AndroidKeyStore");g.init(new KeyGenParameterSpec.Builder(ALIAS,3).setBlockModes("GCM").setEncryptionPaddings("NoPadding").build());return g.generateKey();}
 byte[] get()throws Exception{String enc=p.getString("key",""),iv=p.getString("iv","");if(enc.isEmpty())return null;Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,key(false),new GCMParameterSpec(128,Base64.decode(iv,Base64.NO_WRAP)));return Envelope.secret(new String(c.doFinal(Base64.decode(enc,Base64.NO_WRAP)),StandardCharsets.UTF_8));}
 void put(byte[] raw)throws Exception{Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key(true));byte[] enc=c.doFinal(Envelope.token(raw).getBytes(StandardCharsets.UTF_8));if(!p.edit().putString("key",Base64.encodeToString(enc,Base64.NO_WRAP)).putString("iv",Base64.encodeToString(c.getIV(),Base64.NO_WRAP)).commit())throw new IllegalStateException("保存失败");}
 void clear(){p.edit().clear().commit();}
}
