package com.xz1.filespace;
import android.content.*;import android.database.Cursor;import android.net.Uri;import android.provider.DocumentsContract;import android.provider.DocumentsContract.Document;import java.io.*;import java.util.*;
final class Saf {
 final ContentResolver resolver;Saf(ContentResolver r){resolver=r;}
 static final class Item {final Uri uri;final String name,mime;final long size,modified,flags;Item(Uri u,String n,String m,long s,long t,long f){uri=u;name=n;mime=m;size=s;modified=t;flags=f;}boolean dir(){return Document.MIME_TYPE_DIR.equals(mime);}}
 static final String[] COL={Document.COLUMN_DOCUMENT_ID,Document.COLUMN_DISPLAY_NAME,Document.COLUMN_MIME_TYPE,Document.COLUMN_SIZE,Document.COLUMN_LAST_MODIFIED,Document.COLUMN_FLAGS};
 static final String APK_MIME="application/vnd.android.package-archive"; static boolean apk(String n){return n!=null&&n.toLowerCase(Locale.ROOT).endsWith(".apk");} static String mime(String n){if(apk(n))return APK_MIME;int i=n.lastIndexOf('.');String ext=i>=0?n.substring(i+1).toLowerCase(Locale.ROOT):"";String m=android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);return m==null?"application/octet-stream":m;}
 static Uri root(Uri tree){return DocumentsContract.buildDocumentUriUsingTree(tree,DocumentsContract.getTreeDocumentId(tree));}
 Item from(Cursor c,Uri tree){return new Item(DocumentsContract.buildDocumentUriUsingTree(tree,c.getString(0)),c.getString(1),c.getString(2),c.isNull(3)?-1:c.getLong(3),c.isNull(4)?0:c.getLong(4),c.isNull(5)?0:c.getLong(5));}
 Item stat(Uri u)throws IOException{try(Cursor c=resolver.query(u,COL,null,null,null)){if(c==null||!c.moveToFirst())throw new IOException("文件无法访问");return from(c,u);}}
 List<Item> list(Uri dir)throws IOException{Uri cUri=DocumentsContract.buildChildDocumentsUriUsingTree(dir,DocumentsContract.getDocumentId(dir));List<Item> items=new ArrayList<>();try(Cursor c=resolver.query(cUri,COL,null,null,null)){if(c==null)throw new IOException("无法读取目录");while(c.moveToNext()){if(items.size()>=10000)throw new IOException("目录超过 10000 项，请分文件夹管理");items.add(from(c,dir));}}return items;}
 Item find(Uri dir,String n)throws IOException{for(Item x:list(dir))if(x.name.equalsIgnoreCase(n))return x;return null;}
 Uri create(Uri dir,String mime,String name)throws Exception{FileCore.name(name);List<Item> before=list(dir);for(Item x:before)if(x.name.equalsIgnoreCase(name))throw new IOException("同名文件已存在："+name);Uri u=DocumentsContract.createDocument(resolver,dir,mime,name);if(u==null)throw new IOException("文件提供方拒绝创建");for(Item x:before)if(x.uri.equals(u))throw new IOException("提供方返回已有文件，已停止");Item made=stat(u);if(!made.name.equals(name)){try{DocumentsContract.deleteDocument(resolver,u);}catch(Exception ignored){}throw new IOException("提供方自动改名，已停止");}return u;}
 Item download(Dav client,Dav.Item item,Uri dest)throws Exception{
  if(item.dir)throw new IOException("请选择单个文件");Uri u=create(dest,mime(item.name),item.name);
  try{FileCore.Digest expected;try(OutputStream stream=output(u)){expected=client.download(item,stream);}if(!expected.same(digest(u)))throw new IOException("下载后校验失败");return stat(u);}
  catch(Exception e){try{if(!DocumentsContract.deleteDocument(resolver,u))throw new IOException("文件提供方拒绝删除");}catch(Exception cleanup){throw new IOException((e.getMessage()==null?"下载未完成":e.getMessage())+"；未完成的文件无法自动删除，请手动清理："+item.name,e);}throw e;}
 }
 Uri rename(Item item,Uri dir,String n)throws Exception{FileCore.name(n);if(item.name.equals(n))return item.uri;Item old=find(dir,n);if(old!=null&&!old.uri.equals(item.uri))throw new IOException("同名文件已存在");if((item.flags&Document.FLAG_SUPPORTS_RENAME)==0)throw new IOException("此提供方不支持重命名");Uri u=DocumentsContract.renameDocument(resolver,item.uri,n);if(u==null)throw new IOException("重命名失败");return u;}
 void delete(Item item)throws Exception{if((item.flags&Document.FLAG_SUPPORTS_DELETE)==0||!DocumentsContract.deleteDocument(resolver,item.uri))throw new IOException("提供方不支持删除："+item.name);}
 InputStream input(Uri u)throws IOException{InputStream in=resolver.openInputStream(u);if(in==null)throw new IOException("无法读取");return in;}
 OutputStream output(Uri u)throws IOException{OutputStream out=resolver.openOutputStream(u,"w");if(out==null)throw new IOException("无法写入");return out;}
 FileCore.Digest digest(Uri u)throws Exception{try(InputStream in=input(u)){return FileCore.copy(in,null,FileCore.MAX_TRANSFER);}}
 Uri copy(Item source,Uri dest,boolean move)throws Exception{
  if(source.dir()){if(move)throw new IOException("为避免递归删除，暂不支持整个文件夹移动；请先复制并核对。");return copyFolder(source,dest);}
  if(source.size>FileCore.MAX_TRANSFER)throw new IOException("单个文件超过 4GB 限制");
  Uri u=create(dest,source.mime==null?"application/octet-stream":source.mime,source.name);FileCore.Digest written=null;
  try{try(InputStream in=input(source.uri);OutputStream out=output(u)){written=FileCore.copy(in,out,FileCore.MAX_TRANSFER);}if(!written.same(digest(u))||(source.size>=0&&written.size!=source.size))throw new IOException("复制校验不一致，原文件保留");}
  catch(Exception e){try{DocumentsContract.deleteDocument(resolver,u);}catch(Exception ignored){}throw e;}
  if(move){if(!written.same(digest(source.uri)))throw new IOException("源文件发生变化，保留两份");delete(source);}return u;
 }
 static final class TreeEntry{final Item item;final String path;TreeEntry(Item x,String p){item=x;path=p;}}
 void snapshot(Item folder,String prefix,List<TreeEntry> out,Set<String> seen,int depth)throws Exception{
  if(depth>24||out.size()>2000)throw new IOException("文件夹超过安全复制范围（24 层/2000 项）");
  String identity=folder.uri.getAuthority()+":"+DocumentsContract.getDocumentId(folder.uri);if(!seen.add(identity))throw new IOException("发现目录循环，已停止");
  for(Item i:list(folder.uri)){FileCore.name(i.name);String path=prefix.isEmpty()?i.name:prefix+"/"+i.name;out.add(new TreeEntry(i,path));if(out.size()>2000)throw new IOException("文件夹超过 2000 项");if(i.dir())snapshot(i,path,out,seen,depth+1);}
 }
 Uri copyFolder(Item source,Uri dest)throws Exception{
  List<TreeEntry> all=new ArrayList<>();Set<String> seen=new HashSet<>();snapshot(source,"",all,seen,0);
  String target=dest.getAuthority()+":"+DocumentsContract.getDocumentId(dest);if(seen.contains(target))throw new IOException("不能将文件夹复制到自身或内部");
  long total=0;for(TreeEntry e:all){if(!e.item.dir()&&e.item.size>0){total+=e.item.size;if(total>FileCore.MAX_TRANSFER)throw new IOException("文件夹总大小超过 4 GB");}}
  Uri base=create(dest,Document.MIME_TYPE_DIR,source.name);Map<String,Uri> dirs=new HashMap<>();dirs.put("",base);
  try{for(TreeEntry e:all){int split=e.path.lastIndexOf('/');String parent=split>=0?e.path.substring(0,split):"";Uri d=dirs.get(parent);if(d==null)throw new IOException("目标目录结构异常");if(e.item.dir())dirs.put(e.path,create(d,Document.MIME_TYPE_DIR,e.item.name));else copy(e.item,d,false);}return base;}
  catch(Exception e){throw new IOException("文件夹复制未完成；原文件夹未修改，新目录保留供核对。"+e.getMessage());}
 }
 void extract(Item zip,Uri dest)throws Exception{String name=zip.name.toLowerCase(Locale.ROOT).endsWith(".zip")?zip.name.substring(0,zip.name.length()-4):zip.name+"-解压";Uri base=create(dest,Document.MIME_TYPE_DIR,name);Map<String,Uri> dirs=new HashMap<>();dirs.put("",base);
  try(InputStream in=input(zip.uri)){FileCore.zip(in,(path,folder)->{String[] parts=path.split("/");Uri curr=base;String key="";for(int i=0;i<parts.length-(folder?0:1);i++){key+=("/"+parts[i]);Uri next=dirs.get(key);if(next==null){next=create(curr,Document.MIME_TYPE_DIR,parts[i]);dirs.put(key,next);}curr=next;}if(folder)return null;Uri f=create(curr,mime(parts[parts.length-1]),parts[parts.length-1]);return output(f);});}
  catch(Exception e){throw new IOException("解压未完成；已写入的新目录保留供核对，原 ZIP 不变。"+e.getMessage());}
 }
}
