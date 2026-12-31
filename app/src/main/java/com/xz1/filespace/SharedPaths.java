package com.xz1.filespace;
import java.io.*;import java.nio.file.*;import java.util.*;
final class SharedPaths {
 static boolean within(File root,File file){return root.equals(file)||file.getPath().startsWith(root.getPath()+File.separator);}
 static boolean restricted(String relative){String[] p=relative.split("/");return p.length>=2&&p[0].equalsIgnoreCase("Android")&&(p[1].equalsIgnoreCase("data")||p[1].equalsIgnoreCase("obb"));}
 static boolean protectedNode(String relative){return relative.isEmpty()||relative.equalsIgnoreCase("Android")||restricted(relative);}
 static File resolve(File root,String relative,boolean exists)throws IOException{
  File mount=root.getCanonicalFile();if(!mount.isDirectory())throw new IOException("存储卷不可用");
  if(relative==null||relative.startsWith("/")||relative.contains("\\")||relative.indexOf(0)>=0||restricted(relative))throw new IOException("此路径受系统保护");
  File f=mount;
  if(!relative.isEmpty())for(String segment:relative.split("/",-1)){if(segment.isEmpty()||segment.equals(".")||segment.equals(".."))throw new IOException("路径越界");File child=new File(f,segment);if(Files.isSymbolicLink(child.toPath()))throw new IOException("不访问符号链接");f=child;}
  File canonical=f.getCanonicalFile();if(!within(mount,canonical)||!canonical.equals(f))throw new IOException("路径越界或链接不可用");
  if(exists&&!canonical.exists())throw new IOException("文件不存在");return canonical;
 }
 static String relative(File root,File file)throws IOException{File r=root.getCanonicalFile(),f=file.getCanonicalFile();if(!within(r,f))throw new IOException("路径越界");return r.equals(f)?"":f.getPath().substring(r.getPath().length()+1).replace(File.separatorChar,'/');}
 static File create(File root,String parent,String name,boolean dir)throws IOException{FileCore.name(name);File folder=resolve(root,parent,true);if(!folder.isDirectory())throw new IOException("目标不是文件夹");String rel=parent.isEmpty()?name:parent+"/"+name;if(protectedNode(rel))throw new IOException("此目录受保护");File out=resolve(root,rel,false);if(dir){if(!out.mkdir())throw new IOException("文件夹已存在或无法创建");}else if(!out.createNewFile())throw new IOException("文件已存在");return out;}
 static File rename(File root,String relative,String name)throws IOException{FileCore.name(name);if(protectedNode(relative))throw new IOException("不能重命名存储根目录或受保护目录");File source=resolve(root,relative,true);String parent=relative.contains("/")?relative.substring(0,relative.lastIndexOf('/')):"";String target=parent.isEmpty()?name:parent+"/"+name;if(protectedNode(target))throw new IOException("目标受保护");File out=resolve(root,target,false);if(out.equals(source))return source;if(Files.exists(out.toPath(),LinkOption.NOFOLLOW_LINKS))throw new IOException("同名文件已存在");Files.move(source.toPath(),out.toPath());return out;}
 static void collect(File root,String relative,List<String> files,int depth)throws IOException{if(depth>32||files.size()>=10000)throw new IOException("目录过大，请分批删除");if(protectedNode(relative))throw new IOException("不能删除根目录或受保护目录");File f=resolve(root,relative,true);if(f.isDirectory()){File[] children=f.listFiles();if(children==null)throw new IOException("无法读取目录");for(File child:children)collect(root,relative+"/"+child.getName(),files,depth+1);}files.add(relative);}
 static void delete(File root,String relative)throws IOException{ArrayList<String> nodes=new ArrayList<>();collect(root,relative,nodes,0);for(String n:nodes){File f=resolve(root,n,true);if(!f.delete())throw new IOException("删除未完成："+f.getName());}}
}
