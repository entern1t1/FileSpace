package com.xz1.filespace;
import java.io.*;import java.security.*;import java.util.*;import java.util.zip.*;
final class FileCore {
 static final long MAX_TRANSFER=4L*1024*1024*1024,ZIP_TOTAL=256L*1024*1024,ZIP_SINGLE=64L*1024*1024;
 static final int ZIP_ENTRIES=1000;
 static String name(String s)throws IOException{if(s==null||s.trim().isEmpty()||!s.equals(s.trim())||s.length()>180||s.equals(".")||s.equals(".."))throw new IOException("文件名不安全");for(int i=0;i<s.length();i++){char c=s.charAt(i);if(c=='/'||c=='\\'||c==':'||Character.isISOControl(c))throw new IOException("文件名不安全");}return s;}
 static String zipPath(String s)throws IOException{if(s==null||s.isEmpty()||s.length()>240||s.startsWith("/")||s.indexOf('\\')>=0||s.indexOf(':')>=0)throw new IOException("压缩包路径不安全");String path=s.endsWith("/")?s.substring(0,s.length()-1):s;for(String x:path.split("/",-1))name(x);return path;}
 static String hex(byte[] b){StringBuilder s=new StringBuilder();for(byte x:b)s.append(String.format(Locale.ROOT,"%02x",x&255));return s.toString();}
 static final class Digest{final long size;final String hash;Digest(long n,String h){size=n;hash=h;}boolean same(Digest d){return d!=null&&size==d.size&&hash.equals(d.hash);}}
 static Digest copy(InputStream in,OutputStream out,long max)throws Exception{MessageDigest md=MessageDigest.getInstance("SHA-256");byte[] b=new byte[32768];long n=0;int k;while((k=in.read(b))!=-1){if(Thread.currentThread().isInterrupted())throw new IOException("操作已取消");if(k==0)continue;n+=k;if(n>max)throw new IOException("文件超过大小限制");md.update(b,0,k);if(out!=null)out.write(b,0,k);}return new Digest(n,hex(md.digest()));}
 interface ZipSink{OutputStream open(String path,boolean folder)throws Exception;}
 static List<String> zip(InputStream in,ZipSink sink)throws Exception{
  List<String> items=new ArrayList<>();Set<String> seen=new HashSet<>();long total=0;
  try(ZipInputStream z=new ZipInputStream(in)){ZipEntry e;while((e=z.getNextEntry())!=null){if(items.size()>=ZIP_ENTRIES)throw new IOException("压缩包项目过多");String path=zipPath(e.getName());if(!seen.add(path.toLowerCase(Locale.ROOT)))throw new IOException("压缩包有重复路径");boolean folder=e.isDirectory();if(e.getSize()>ZIP_SINGLE)throw new IOException("单项解压过大");items.add(path+(folder?"/":""));if(folder){if(sink!=null)sink.open(path,true);}else{long remaining=Math.min(ZIP_SINGLE,ZIP_TOTAL-total);try(OutputStream out=sink==null?null:sink.open(path,false)){Digest d=copy(z,out,remaining);total+=d.size;}}z.closeEntry();}}
  return items;
 }
 static String size(long n){if(n<0)return "未知大小";if(n<1024)return n+" B";String[] units={"KB","MB","GB","TB"};double x=n/1024d;int i=0;while(x>=1024&&i<units.length-1){x/=1024;i++;}return String.format(Locale.ROOT,"%.1f %s",x,units[i]);}
}
