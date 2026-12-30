package com.rehan.cityhome;
/** Drawing surface, implemented by Android's Canvas on the stereo and by Java2D for previews and tests. */
public interface G {
  void rect(float x,float y,float w,float h,float r,int argb);
  void path(String d,float x,float y,float sx,float sy,int argb,float stroke);
  void text(String s,float x,float base,float size,int weight,int argb,int align);
  float width(String s,float size,int weight);
  void poly(float[] p,int n,int argb,float stroke);
  /** Filled shape with a vertical gradient between y0 and y1; flat when y0==y1. */
  void quad(float[] p,int n,int top,int bot,float y0,float y1);
  void image(Object img,float x,float y,float w,float h,float r,float alpha);
  /** Part of a picture, from one share of its width to another. Everything else stays untouched. */
  void strip(Object img,float x,float y,float w,float h,float from,float to,float alpha);
  /** Adds light: the image is tinted, scaled by alpha and added to what is already there. */
  void add(Object img,float x,float y,float w,float h,int tint,float alpha);
}
