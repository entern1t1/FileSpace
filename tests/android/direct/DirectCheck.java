package com.xz1.filespace.qa;
import android.app.*;import android.os.*;import android.content.*;import android.database.Cursor;import android.net.Uri;import android.provider.DocumentsContract;import android.provider.DocumentsContract.Document;import java.lang.reflect.*;import java.util.*;import java.io.*;import java.nio.file.*;
public final class DirectCheck extends Instrumentation{
 int n=0;Bundle args;public void onCreate(Bundle b){args=b;start();}
 void check(boolean x){if(!x)throw new AssertionError("check "+(n+1));n++;}
 Object invoke(Class<?> c,String name,Class<?>[] types,Object instance,Object... values)throws Exception{Method m=c.getDeclaredMethod(name,types);m.setAccessible(true);return m.invoke(instance,values);}
 Object field(Object obj,String name)throws Exception{Field f=obj.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(obj);}
 interface Work{void run()throws Exception;}
 void reject(Work w)throws Exception{n++;try{w.run();throw new AssertionError("wanted rejection "+n);}catch(InvocationTargetException e){if(!(e.getCause() instanceof Exception))throw e;}catch(Exception e){}}
 public void onStart(){Bundle out=new Bundle();try{Context c=getTargetContext();ClassLoader loader=c.getClassLoader();Class<?> docs=loader.loadClass("com.xz1.filespace.SharedDocuments"),volume=loader.loadClass("com.xz1.filespace.SharedDocuments$Volume"),saf=loader.loadClass("com.xz1.filespace.Saf"),item=loader.loadClass("com.xz1.filespace.Saf$Item"),shared=loader.loadClass("com.xz1.filespace.SharedPaths");
  boolean allowed=(Boolean)invoke(docs,"allowed",new Class[]{Context.class},null,c);check(allowed);List<?> vols=(List<?>)invoke(docs,"volumes",new Class[]{Context.class},null,c);check(!vols.isEmpty());Object vol=vols.get(0);check(field(vol,"id").equals("primary"));Uri tree=(Uri)invoke(docs,"tree",new Class[]{volume},null,vol),root=DocumentsContract.buildDocumentUriUsingTree(tree,DocumentsContract.getTreeDocumentId(tree));
  Constructor<?> ctor=saf.getDeclaredConstructor(ContentResolver.class);ctor.setAccessible(true);Object manager=ctor.newInstance(c.getContentResolver());Object rootItem=invoke(saf,"stat",new Class[]{Uri.class},manager,root);check(field(rootItem,"name").equals("内部共享存储"));
  String name="FileSpace102-QA-"+System.currentTimeMillis();Uri dir=(Uri)invoke(saf,"create",new Class[]{Uri.class,String.class,String.class},manager,root,Document.MIME_TYPE_DIR,name);check(dir!=null);
  Object d=invoke(saf,"stat",new Class[]{Uri.class},manager,dir);check(field(d,"name").equals(name));Uri file=(Uri)invoke(saf,"create",new Class[]{Uri.class,String.class,String.class},manager,dir,"text/plain","sample.txt");try(OutputStream stream=(OutputStream)invoke(saf,"output",new Class[]{Uri.class},manager,file)){stream.write("synthetic direct fixture".getBytes("UTF-8"));}
  check(((List<?>)invoke(saf,"list",new Class[]{Uri.class},manager,dir)).size()==1);
  try(InputStream stream=(InputStream)invoke(saf,"input",new Class[]{Uri.class},manager,file)){byte[] b=new byte[64];int count=stream.read(b);check(new String(b,0,count,"UTF-8").equals("synthetic direct fixture"));}
  reject(()->invoke(saf,"create",new Class[]{Uri.class,String.class,String.class},manager,dir,"text/plain","sample.txt"));
  Object f=invoke(saf,"stat",new Class[]{Uri.class},manager,file);Uri renamed=(Uri)invoke(saf,"rename",new Class[]{item,Uri.class,String.class},manager,f,dir,"renamed.txt");Object r=invoke(saf,"stat",new Class[]{Uri.class},manager,renamed);check(field(r,"name").equals("renamed.txt"));
  Uri target=(Uri)invoke(saf,"create",new Class[]{Uri.class,String.class,String.class},manager,dir,Document.MIME_TYPE_DIR,"copies");Uri copied=(Uri)invoke(saf,"copy",new Class[]{item,Uri.class,boolean.class},manager,r,target,false);check(copied!=null);check(invoke(saf,"stat",new Class[]{Uri.class},manager,renamed)!=null);
  reject(()->invoke(saf,"copy",new Class[]{item,Uri.class,boolean.class},manager,r,target,false));
  Uri target2=(Uri)invoke(saf,"create",new Class[]{Uri.class,String.class,String.class},manager,dir,Document.MIME_TYPE_DIR,"moves");Uri moved=(Uri)invoke(saf,"copy",new Class[]{item,Uri.class,boolean.class},manager,r,target2,true);check(moved!=null);reject(()->invoke(saf,"stat",new Class[]{Uri.class},manager,renamed));try(InputStream stream=(InputStream)invoke(saf,"input",new Class[]{Uri.class},manager,moved)){byte[] b=new byte[64];int count=stream.read(b);check(new String(b,0,count,"UTF-8").equals("synthetic direct fixture"));}
  Uri protectedUri=DocumentsContract.buildDocumentUriUsingTree(tree,"primary:Android/data");reject(()->invoke(saf,"stat",new Class[]{Uri.class},manager,protectedUri));
  Uri traversal=DocumentsContract.buildDocumentUriUsingTree(tree,"primary:../");reject(()->invoke(saf,"stat",new Class[]{Uri.class},manager,traversal));
  // Symlink safety fixture in app cache, not on shared storage.
  Path tmp=Files.createTempDirectory(c.getCacheDir().toPath(),"sharedpaths-qa");Path sandbox=Files.createDirectory(tmp.resolve("root"));Path outside=Files.createDirectory(tmp.resolve("outside"));Files.write(outside.resolve("keep.txt"),new byte[]{1});Path link=Files.createSymbolicLink(sandbox.resolve("link"),outside);
  reject(()->invoke(shared,"resolve",new Class[]{File.class,String.class,boolean.class},null,sandbox.toFile(),"link/keep.txt",true));check(Files.exists(outside.resolve("keep.txt")));Files.delete(link);Files.delete(outside.resolve("keep.txt"));Files.delete(outside);Files.delete(sandbox);Files.delete(tmp);
  invoke(saf,"delete",new Class[]{item},manager,invoke(saf,"stat",new Class[]{Uri.class},manager,dir));reject(()->invoke(saf,"stat",new Class[]{Uri.class},manager,dir));
  out.putString("stream","actual Android direct provider permission, root, create/read/write/rename/copy/move/delete, protected and symlink checks "+n+" passed\n");finish(Activity.RESULT_OK,out);
 }catch(Throwable e){out.putString("stream",android.util.Log.getStackTraceString(e));finish(Activity.RESULT_CANCELED,out);}}
}
