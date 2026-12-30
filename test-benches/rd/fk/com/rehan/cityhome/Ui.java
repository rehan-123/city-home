package com.rehan.cityhome;
class Ui{String screen="cc";int sec=8;static class Row{String id,title,sub,value="";int type;boolean on,ok=true;Row(String i,int t,String n,String s){id=i;type=t;title=n;sub=s;}Row val(String v){value=v;return this;}Row on(boolean b){on=b;return this;}Row ok(boolean b){ok=b;return this;}}}
