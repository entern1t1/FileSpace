package com.xz1.filespace;
import android.content.Context;import android.graphics.*;import android.view.View;
final class FileGlyph extends View {
 final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);final int color,bg;final String kind;final boolean selected;
 FileGlyph(Context c,String k,int a,int b,boolean s){super(c);kind=k;color=a;bg=b;selected=s;}
 void stroke(Canvas c,Path q){p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);c.drawPath(q,p);}
 protected void onDraw(Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight();p.setColor(bg);p.setStyle(Paint.Style.FILL);c.drawRoundRect(0,0,w,h,w*.27f,w*.27f,p);c.save();c.translate((w-h)/2,0);c.scale(h/32f,h/32f);Path q=new Path();
 if(selected){q.moveTo(8,16);q.lineTo(13,21);q.lineTo(24,10);stroke(c,q);}
 else if(kind.equals("▱")){q.moveTo(5,10);q.lineTo(5,8);q.quadTo(5,6,8,6);q.lineTo(14,6);q.lineTo(17,9);q.lineTo(24,9);q.quadTo(27,9,27,12);q.lineTo(27,24);q.quadTo(27,26,25,26);q.lineTo(7,26);q.quadTo(5,26,5,24);q.close();p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawPath(q,p);p.setColor(bg);c.drawRoundRect(8,13,24,21,2,2,p);}
 else if(kind.equals("音")){q.moveTo(13,22);q.lineTo(13,7);q.lineTo(24,4);q.lineTo(24,19);stroke(c,q);p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawOval(6,19,14,26,p);c.drawOval(17,16,25,23,p);}
 else if(kind.equals("图")){q.addRoundRect(5,6,27,26,3,3,Path.Direction.CW);stroke(c,q);p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawCircle(11,12,2.5f,p);q.reset();q.moveTo(7,24);q.lineTo(14,16);q.lineTo(19,21);q.lineTo(23,17);q.lineTo(26,24);q.close();c.drawPath(q,p);}
 else if(kind.equals("书")){q.moveTo(16,8);q.quadTo(10,5,5,7);q.lineTo(5,25);q.quadTo(11,22,16,25);q.quadTo(21,22,27,25);q.lineTo(27,7);q.quadTo(22,5,16,8);q.lineTo(16,25);stroke(c,q);}
 else{q.moveTo(8,5);q.lineTo(21,5);q.lineTo(25,10);q.lineTo(25,27);q.lineTo(8,27);q.close();q.moveTo(21,5);q.lineTo(21,10);q.lineTo(25,10);stroke(c,q);if(kind.equals("ZIP")){p.setColor(color);p.setStyle(Paint.Style.FILL);for(int i=0;i<5;i++)c.drawRect(14+(i%2)*2,9+i*3,17+(i%2)*2,11+i*3,p);}else{q.reset();q.moveTo(12,14);q.lineTo(21,14);q.moveTo(12,19);q.lineTo(21,19);q.moveTo(12,23);q.lineTo(18,23);stroke(c,q);}}
 c.restore();}
}
