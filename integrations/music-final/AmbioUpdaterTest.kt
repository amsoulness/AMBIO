package echo.music.iad1tya.ui.musicdesign
import org.junit.Test
import org.junit.Assert.*
class AmbioUpdaterTest {
 private fun release(v:String,draft:Boolean=false,url:String="https://github.com/amsoulness/AMBIO/releases/download/v${v.removePrefix("v").removePrefix("V")}/AMBIO-v${v.removePrefix("v").removePrefix("V")}.apk")=AmbioRelease(v,null,url,draft=draft,prerelease=true)
 @Test fun detectsNewTestWithoutCode(){assertTrue(AmbioVersionComparator.compare("v0.1.0-test.17","0.1.0-test.16")>0)}
 @Test fun numericPrerelease(){assertTrue(AmbioVersionComparator.compare("0.1.0-test.10","0.1.0-test.9")>0)}
 @Test fun stablePromotion(){assertTrue(AmbioVersionComparator.compare("0.1.0","0.1.0-test.16")>0)}
 @Test fun prefixes(){assertEquals(0,AmbioVersionComparator.compare("V0.1.0-test.16","v0.1.0-test.16"))}
 @Test fun aheadCopy(){val text=AmbioUpdatePolicy.status("0.1.0-test.16",191,release("0.1.0-test.15"));assertTrue(text.startsWith("Ahead of published release"));assertFalse(text.contains("up to date"))}
 @Test fun equalCopy(){assertEquals("You're up to date (0.1.0-test.16)",AmbioUpdatePolicy.status("0.1.0-test.16",191,release("v0.1.0-test.16")))}
 @Test fun installedReleaseIsNeverOfferedAgainWhenTagAndBuildMatch(){
  val installed="5.0.5";val installedCode=310L
  val published=AmbioRelease("v5.0.5",310,"https://github.com/amsoulness/AMBIO/releases/download/v5.0.5/AMBIO-v5.0.5.apk")
  assertEquals(0,AmbioVersionComparator.compare(published.version,installed,published.code,installedCode))
  assertFalse(AmbioVersionComparator.compare(published.version,installed,published.code,installedCode)>0)
  assertEquals("You're up to date (5.0.5)",AmbioUpdatePolicy.status(installed,installedCode,published))
 }
 @Test fun spacedReleaseVersionCodeIsRecognized(){
  assertEquals(306L,releaseVersionCode("# AMBIO v5.0.1\n\nVersion code: 306\n"))
  assertEquals(307L,releaseVersionCode("versionCode: 307"))
 }
 @Test fun skipsDraftAndMissingApk(){assertEquals("0.1.0-test.17",AmbioUpdatePolicy.select(listOf(release("0.1.0-test.18",true),release("0.1.0-test.19",url=""),release("0.1.0-test.17")),true)?.version)}
 @Test fun stablePolicyExcludesTests(){assertNull(AmbioUpdatePolicy.select(listOf(release("0.1.0-test.17")),false))}
 @Test fun errorsNeverClaimCurrent(){for(code in listOf(null,403,500)){val message=AmbioUpdatePolicy.failure(code);assertFalse(message.contains("up to date"));assertTrue(message.contains("retry",true))}}
 @Test fun buildCodeTieBreak(){assertTrue(AmbioVersionComparator.compare("0.1.0-test.16","0.1.0-test.16",192,191)>0)}
 @Test fun masterControlApkCannotBeSelectedAsAmbio(){assertFalse(AmbioUpdatePolicy.isMainApk("https://github.com/amsoulness/AMBIO/releases/download/v3.0.0/AMBIO-MasterControl-v3.0.0.apk"));assertTrue(AmbioUpdatePolicy.isMainApk(release("3.0.0").url))}
}
