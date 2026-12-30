package com.xz1.soundspace;
import android.content.*;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.security.*;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import java.nio.charset.StandardCharsets;
import java.io.IOException;
import java.util.UUID;

final class CredentialsStore {
 static final String ALIAS="xz1-soundspace-webdav";
 static final String V2=ALIAS+"-v2";
 static final class Profile {
  final String url,user,password;
  Profile(String u,String n,String p){url=u;user=n;password=p;}
  DavClient client(){return new DavClient(url,user,password);}
 }
 static SharedPreferences prefs(Context c){return c.getSharedPreferences("dav",Context.MODE_PRIVATE);}
 static boolean configured(Context c){return !prefs(c).getString("url","").isEmpty();}
 static KeyStore keys()throws Exception{KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);return ks;}
 static synchronized javax.crypto.SecretKey key(String alias,boolean create)throws Exception{
  KeyStore ks=keys();
  if(!ks.containsAlias(alias)){
   if(!create)throw new GeneralSecurityException("登录密钥已丢失");
   KeyGenerator kg=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
   kg.init(new KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setUserAuthenticationRequired(false).setRandomizedEncryptionRequired(true).build());kg.generateKey();
  }
  javax.crypto.SecretKey result=(javax.crypto.SecretKey)ks.getKey(alias,null);if(result==null)throw new GeneralSecurityException("登录密钥无法使用");return result;
 }
 static synchronized Profile read(Context c)throws Exception {
  SharedPreferences p=prefs(c);String url=p.getString("url","");if(url.isEmpty())return null;
  String alias=p.getString("keyAlias",ALIAS),iv=p.getString("iv",""),encrypted=p.getString("cipher","");
  if(iv.isEmpty()||encrypted.isEmpty()||!alias.startsWith(ALIAS))throw new GeneralSecurityException("已保存的登录不完整");
  Cipher ci=Cipher.getInstance("AES/GCM/NoPadding");ci.init(Cipher.DECRYPT_MODE,key(alias,false),new GCMParameterSpec(128,Base64.decode(iv,Base64.NO_WRAP)));
  String pass=new String(ci.doFinal(Base64.decode(encrypted,Base64.NO_WRAP)),StandardCharsets.UTF_8);
  if(pass.isEmpty())throw new GeneralSecurityException("已保存的登录不完整");
  return new Profile(url,p.getString("user",""),pass);
 }
 static DavClient load(Context c)throws Exception{Profile p=read(c);return p==null?null:p.client();}
 static synchronized void save(Context c,String url,String user,String password)throws Exception{
  if(url==null||url.isEmpty()||user==null||user.isEmpty()||password==null||password.isEmpty())throw new IllegalArgumentException("登录信息不完整");
  SharedPreferences p=prefs(c);String priorAlias=p.getString("keyAlias",ALIAS),alias=V2;Cipher ci=Cipher.getInstance("AES/GCM/NoPadding");
  // The original alias remains readable after an update. If a device has lost or invalidated
  // its key, a newly verified password can use a new key rather than repeatedly failing.
  try{ci.init(Cipher.ENCRYPT_MODE,key(alias,true));}catch(GeneralSecurityException first){alias=V2+"-"+UUID.randomUUID();ci=Cipher.getInstance("AES/GCM/NoPadding");ci.init(Cipher.ENCRYPT_MODE,key(alias,true));}
  byte[] encrypted=ci.doFinal(password.getBytes(StandardCharsets.UTF_8));
  String[] names={"url","user","iv","cipher","keyAlias"};String[] previous=new String[names.length];boolean[] existed=new boolean[names.length];
  for(int i=0;i<names.length;i++){existed[i]=p.contains(names[i]);previous[i]=p.getString(names[i],"");}
  // Synchronous commit means the successful save is already on persistent storage.
  boolean persisted=p.edit().putString("url",url).putString("user",user).putString("iv",Base64.encodeToString(ci.getIV(),Base64.NO_WRAP)).putString("cipher",Base64.encodeToString(encrypted,Base64.NO_WRAP)).putString("keyAlias",alias).commit();
  try{
   if(!persisted)throw new IOException("登录无法保存，请检查设备存储空间");
   Profile verified=read(c);if(verified==null||!verified.url.equals(url)||!verified.user.equals(user)||!verified.password.equals(password))throw new IOException("登录保存未通过校验");
  }catch(Exception failure){SharedPreferences.Editor rollback=p.edit();for(int i=0;i<names.length;i++)if(existed[i])rollback.putString(names[i],previous[i]);else rollback.remove(names[i]);rollback.commit();throw new IOException("登录保存失败，原有登录已保留",failure);}
  if(!priorAlias.equals(alias)&&priorAlias.startsWith(ALIAS))try{keys().deleteEntry(priorAlias);}catch(Exception ignored){}
 }
 static synchronized void clear(Context c)throws Exception{
  SharedPreferences p=prefs(c);String alias=p.getString("keyAlias",ALIAS);
  String[] names={"url","user","iv","cipher","keyAlias"};String[] old=new String[names.length];boolean[] existed=new boolean[names.length];SharedPreferences.Editor editor=p.edit();for(int i=0;i<names.length;i++){existed[i]=p.contains(names[i]);old[i]=p.getString(names[i],"");editor.remove(names[i]);}if(!editor.commit()){SharedPreferences.Editor rollback=p.edit();for(int i=0;i<names.length;i++)if(existed[i])rollback.putString(names[i],old[i]);rollback.commit();throw new IOException("暂时无法清除登录，请重试");}
  if(alias.startsWith(ALIAS))try{keys().deleteEntry(alias);}catch(Exception ignored){}
 }
}
