package app.player.resolver

import org.junit.Assert.*
import org.junit.Test

class PublicDriveLinkTest {
 private val id="public_video_12345"
 @Test fun shareAndOpenLinksRetainResourceKey(){
  val file=PublicDriveLink.parse("https://drive.google.com/file/d/$id/view?usp=sharing&resourcekey=0-test")!!
  assertEquals(id,file.id);assertTrue(file.downloadUrl.contains("resourcekey=0-test"))
  assertEquals(id,PublicDriveLink.parse("https://drive.google.com/open?id=$id")?.id)
 }
 @Test fun foreignHostsCredentialsAndFoldersAreRejected(){
  for(url in listOf("https://drive.google.com.evil.example/file/d/$id/view","https://user@drive.google.com/file/d/$id/view","file:///file/d/$id","https://drive.google.com/drive/folders/$id"))assertNull(PublicDriveLink.parse(url))
 }
 private fun form(action:String="https://drive.usercontent.google.com/download",file:String=id)="""<html><form id='download-form' action='$action' method='get'>
 <input type='hidden' name='id' value='$file'><input type='hidden' name='export' value='download'>
 <input type='hidden' name='confirm' value='t'><input type='hidden' name='uuid' value='abc&amp;123'>
 </form></html>"""
 @Test fun normalLargeFileConfirmationIsParsed(){
  val next=PublicDriveConfirmation.next("https://drive.google.com/uc",form(),PublicDriveLink(id,"key-1"))!!
  assertTrue(next.startsWith("https://drive.usercontent.google.com/download?"))
  assertTrue(next.contains("id=$id"));assertTrue(next.contains("uuid=abc%26123"));assertTrue(next.contains("resourcekey=key-1"))
 }
 @Test fun loginAndQuotaPagesAreNotSubmitted(){
  assertNull(PublicDriveConfirmation.next("https://drive.google.com/uc","<html><form id='login'>password</form></html>",PublicDriveLink(id)))
  assertNull(PublicDriveConfirmation.next("https://drive.google.com/uc","<p>Download quota exceeded</p>",PublicDriveLink(id)))
 }
 @Test fun maliciousConfirmationHostIsRejected(){
  try{PublicDriveConfirmation.next("https://drive.google.com/uc",form("https://evil.example/download"),PublicDriveLink(id));fail("Foreign confirmation must fail")}
  catch(_:IllegalArgumentException){}
 }
 @Test fun confirmationCannotChangeTheSelectedFile(){
  try{PublicDriveConfirmation.next("https://drive.google.com/uc",form(file="another_file_123"),PublicDriveLink(id));fail("Wrong file must fail")}
  catch(_:IllegalArgumentException){}
 }
}
