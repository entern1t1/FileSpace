package com.xz1.filespace;
import java.nio.file.*;import java.io.*;import java.util.*;
public class SharedPathsTest {
 static int n;interface Work{void go()throws Exception;}static void yes(boolean condition){n++;if(!condition)throw new AssertionError("check "+n);}
 static void reject(Work w){n++;try{w.go();throw new AssertionError("expected refusal "+n);}catch(Exception e){}}
 public static void main(String[] args)throws Exception{
  Path parent=Files.createTempDirectory("filespace-path-test");File root=Files.createDirectory(parent.resolve("shared")).toFile(),outside=Files.createDirectory(parent.resolve("outside")).toFile();Files.writeString(outside.toPath().resolve("keep.txt"),"outside");
  yes(SharedPaths.resolve(root,"",true).equals(root.getCanonicalFile()));for(String bad:new String[]{"../outside/keep.txt","/outside","a/../../outside","a//b","a/./b","Android/data","Android/data/a","Android/OBB/private","Android/Obb","a\\b"})reject(()->SharedPaths.resolve(root,bad,false));
  File a=SharedPaths.create(root,"","A",true);yes(a.isDirectory());File f=SharedPaths.create(root,"A","test.txt",false);Files.writeString(f.toPath(),"original");reject(()->SharedPaths.create(root,"A","test.txt",false));yes(Files.readString(f.toPath()).equals("original"));reject(()->SharedPaths.create(root,"A","../escape",false));reject(()->SharedPaths.create(root,"","Android",true));
  File f2=SharedPaths.rename(root,"A/test.txt","renamed.txt");yes(!f.exists()&&Files.readString(f2.toPath()).equals("original"));File collision=SharedPaths.create(root,"A","collision.txt",false);Files.writeString(collision.toPath(),"keep");reject(()->SharedPaths.rename(root,"A/renamed.txt","collision.txt"));yes(Files.readString(collision.toPath()).equals("keep")&&f2.exists());
  reject(()->SharedPaths.delete(root,""));reject(()->SharedPaths.delete(root,"Android"));reject(()->SharedPaths.rename(root,"","bad"));yes(SharedPaths.relative(root,f2).equals("A/renamed.txt"));
  Files.createDirectories(root.toPath().resolve("Android/data/protected"));Files.writeString(root.toPath().resolve("Android/data/protected/private.txt"),"test");reject(()->SharedPaths.delete(root,"Android/data/protected"));reject(()->SharedPaths.delete(root,"Android"));yes(Files.exists(root.toPath().resolve("Android/data/protected/private.txt")));
  boolean symlink=false;try{Files.createSymbolicLink(root.toPath().resolve("A/link"), outside.toPath());symlink=true;}catch(Exception e){System.out.println("Symlink fixture unavailable on this host: "+e.getClass().getSimpleName());}
  if(symlink){reject(()->SharedPaths.resolve(root,"A/link/keep.txt",true));reject(()->SharedPaths.delete(root,"A"));yes(Files.exists(outside.toPath().resolve("keep.txt")));Files.delete(root.toPath().resolve("A/link"));}
  SharedPaths.delete(root,"A");yes(!a.exists());yes(Files.readString(outside.toPath().resolve("keep.txt")).equals("outside"));
  // Test cleanup only within the temp directory we created.
  try(java.util.stream.Stream<Path> stream=Files.walk(parent)){for(Path node:(Iterable<Path>)stream.sorted(Comparator.reverseOrder())::iterator)Files.deleteIfExists(node);}
  System.out.println(n+" direct shared filesystem safety checks passed; symlink fixture "+(symlink?"verified":"unavailable"));
 }
}
