package com.xz1.soundspace;
/** Stored credentials can only be reused with the connection they were saved for. */
final class CredentialPolicy {
 static String trim(String value){return value==null?"":value.trim();}
 static boolean reuse(String address,String account,String savedAddress,String savedAccount){
  return !trim(savedAddress).isEmpty()&&!trim(savedAccount).isEmpty()&&trim(address).equals(trim(savedAddress))&&trim(account).equals(trim(savedAccount));
 }
}
