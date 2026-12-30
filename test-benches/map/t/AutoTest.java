package com.rehan.cityhome;
public class AutoTest{static void eq(Object a,Object b){if(!String.valueOf(a).equals(String.valueOf(b)))throw new RuntimeException("got "+a+", expected "+b);}
 public static void main(String[] z){Auto a=new Auto();eq(a.look(false,false,"",1000),null);eq(a.seen(),"Not seen");eq(a.state(1000),"");
  // cable in, TLink never reacts
  eq(a.look(true,false,"RMX5030",2000),"USB: phone seen (RMX5030)");eq(a.look(true,false,"RMX5030",3000),null);eq(a.seen(),"RMX5030");eq(a.state(3000),"Waiting");eq(a.state(20000),"Never started");eq(a.look(false,false,"",21000),"USB: phone gone");eq(a.seen(),"Unplugged");eq(a.state(21000),"Never started");
  // a good handshake: leaves the port, comes back as an accessory, stays
  a.look(true,false,"RMX5030",40000);a.look(false,false,"",41000);eq(a.look(false,true,"",41600),"USB: phone is in Android Auto mode");eq(a.state(50000),"Running");eq(a.seen(),"RMX5030");
  // the session falls over after 7 s and the phone comes back as a phone
  eq(a.look(false,false,"",48600),"USB: Android Auto mode ended after 7 s");eq(a.state(48700),"Dropped after 7 s");a.look(true,false,"RMX5030",49500);eq(a.state(70000),"Dropped after 7 s");
  // unplugged and tried again later: a fresh start
  a.look(false,false,"",71000);a.look(true,false,"RMX5030",90000);eq(a.state(91000),"Waiting");
  eq(Auto.accessory(0x18d1,0x2d01),true);eq(Auto.accessory(0x18d1,0x4ee7),false);eq(Auto.maker(0x22d9),true);eq(Auto.maker(0x1d6b),false);System.out.println("Android Auto check tests passed");}}
