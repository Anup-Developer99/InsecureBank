package com.anup.insecurebank;
import java.util.*;
public final class ScanReport { public String fileName="",packageName="Unknown",versionName="Unknown"; public int versionCode; public final List<Finding> findings=new ArrayList<>(); public int count(String s){int n=0;for(Finding f:findings)if(s.equals(f.severity))n++;return n;} }
