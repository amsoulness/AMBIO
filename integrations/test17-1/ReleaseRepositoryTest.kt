package echo.music.iad1tya.ui.musicdesign
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
@RunWith(RobolectricTestRunner::class)
class ReleaseRepositoryTest {
 private val main="https://github.com/amsoulness/AMBIO/releases/download/v0.1.0-test.17.1/AMBIO-v0.1.0-test.17.1.apk"
 private fun release(url:String=main,draft:Boolean=false)="""[{"tag_name":"v0.1.0-test.17.1","prerelease":true,"draft":$draft,"body":"versionCode: 193","assets":[{"name":"${url.substringAfterLast('/')}","browser_download_url":"$url","size":100,"digest":"sha256:${"a".repeat(64)}"}]}]"""
 @Test fun prereleaseIncludesNumericPatchAndBuild(){
  val repo=AmbioReleaseRepository(UpdateTransport {_,fresh->assertTrue(fresh);UpdateHttpResult(200,release())})
  val result=repo.fetch("0.1.0-test.16",191,false,true)
  assertEquals(193L,result.code);assertEquals(main,result.url)
  assertTrue(AmbioUpdatePolicy.status("0.1.0-test.16",191,result).startsWith("Update available"))
 }
 @Test fun excludesCompanionAndDraft(){
  val repo=AmbioReleaseRepository()
  assertTrue(repo.parseReleases(release(main.replace("AMBIO-v","AMBIO-MasterControl-v"))).isEmpty())
  assertNull(AmbioUpdatePolicy.select(repo.parseReleases(release(draft=true)),true))
 }
 @Test fun deniedNetworkNeverPretendsCurrent(){
  val repo=AmbioReleaseRepository(UpdateTransport {_,_->UpdateHttpResult(403,"")})
  try {repo.fetch("0.1.0-test.16",191,true,true);fail("Expected failure")}
  catch(error:AmbioUpdateException){assertEquals(403,error.statusCode)}
 }
 @Test fun olderRemoteReportsAhead(){
  val result=AmbioReleaseRepository().parseReleases(release()).single()
  assertTrue(AmbioUpdatePolicy.status("0.1.0-test.18",194,result).startsWith("Ahead of published release"))
 }
}
