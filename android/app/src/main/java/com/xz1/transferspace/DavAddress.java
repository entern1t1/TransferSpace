package com.xz1.transferspace;
import java.net.URI;
import java.util.*;
/** HTTPS-only dedicated collection. No embedded credentials, queries, redirects or traversal. */
final class DavAddress {
 static URI collection(String raw){
  if(raw==null||raw.length()>2048||!raw.equals(raw.trim()))throw new IllegalArgumentException("请输入完整 HTTPS 文件夹地址");
  URI u;try{u=URI.create(raw);}catch(Exception e){throw new IllegalArgumentException("文件夹地址无效");}
  if(!"https".equalsIgnoreCase(u.getScheme())||u.getHost()==null||u.getRawUserInfo()!=null||u.getRawQuery()!=null||u.getRawFragment()!=null||u.getPort()<-1||u.getPort()>65535)throw new IllegalArgumentException("仅支持没有内嵌账号和参数的 HTTPS 文件夹");
  String rawPath=u.getRawPath(),path=u.getPath();if(path==null||path.isEmpty()||path.equals("/")||rawPath==null)throw new IllegalArgumentException("请选择独立笔记文件夹，不能是服务器根目录");
  String low=rawPath.toLowerCase(Locale.ROOT);if(low.contains("%2f")||low.contains("%5c")||path.indexOf(92)>=0)throw new IllegalArgumentException("文件夹路径无效");
  for(String part:path.split("/",-1))if(part.equals(".")||part.equals(".."))throw new IllegalArgumentException("不允许相对路径");
  for(int i=0;i<path.length();i++)if(Character.isISOControl(path.charAt(i)))throw new IllegalArgumentException("文件夹路径无效");
  return URI.create(raw.endsWith("/")?raw:raw+"/");
 }
 static boolean user(String s){if(s==null||s.isEmpty()||s.length()>256||s.indexOf(':')>=0)return false;for(int i=0;i<s.length();i++)if(Character.isISOControl(s.charAt(i)))return false;return true;}
 static boolean password(String s){if(s==null||s.isEmpty()||s.length()>512)return false;for(int i=0;i<s.length();i++)if(Character.isISOControl(s.charAt(i)))return false;return true;}
 static int port(URI u){return u.getPort()<0?443:u.getPort();}
 static String child(URI root,String href){
  try{
   URI u=root.resolve(href);if(!"https".equalsIgnoreCase(u.getScheme())||u.getHost()==null||!root.getHost().equalsIgnoreCase(u.getHost())||port(root)!=port(u)||u.getRawUserInfo()!=null||u.getRawQuery()!=null||u.getRawFragment()!=null)return "";
   String p=u.getPath(),rp=root.getPath();if(p==null||!p.startsWith(rp))return "";String name=p.substring(rp.length());
   if(!name.matches("[a-f0-9]{32}-[a-f0-9]{32}[.]ts1")||name.indexOf('/')>=0||name.indexOf(92)>=0)return "";
   return name;
  }catch(Exception e){return "";}
 }
}
