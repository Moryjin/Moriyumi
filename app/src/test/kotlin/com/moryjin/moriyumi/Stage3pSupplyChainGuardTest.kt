package com.moryjin.moriyumi

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Stage 3P (P3-11) Supply Chain & CI Regression Guard:
 * - Every `uses:` in `.github/workflows` YAML files must be pinned to a 40-char commit SHA.
 * - `ci.yml` must enforce the merged-manifest INTERNET ban gate and SEC-04 release signing guard.
 */
class Stage3pSupplyChainGuardTest {

    private fun repoRoot(): File {
        var dir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        repeat(4) {
            if (File(dir, "settings.gradle.kts").exists()) return dir
            dir = dir.parentFile ?: return dir
        }
        return dir
    }

    @Test
    fun allGithubWorkflowActionsArePinnedTo40CharCommitShas() {
        val wfDir = File(repoRoot(), ".github/workflows")
        assertTrue(".github/workflows must exist", wfDir.exists())
        val usesRegex = Regex("""uses:\s*([^\s#]+)""")
        val shaRefRegex = Regex("""^[^@]+@[0-9a-f]{40}$""")
        val unpinned = mutableListOf<String>()

        wfDir.listFiles { f -> f.extension == "yml" || f.extension == "yaml" }?.forEach { file ->
            file.readLines().forEachIndexed { idx, line ->
                val match = usesRegex.find(line) ?: return@forEachIndexed
                val ref = match.groupValues[1].trim()
                if (!ref.startsWith("./") && !shaRefRegex.matches(ref)) {
                    unpinned += "${file.name}:${idx + 1} -> $ref"
                }
            }
        }
        assertTrue("All GitHub Actions must be pinned to 40-char commit SHAs, found unpinned: $unpinned", unpinned.isEmpty())
    }

    @Test
    fun ciWorkflowEnforcesInternetBanAndSigningFailFast() {
        val ci = File(repoRoot(), ".github/workflows/ci.yml").readText()
        assertTrue("ci.yml must check merged manifest for INTERNET", ci.contains("android.permission.INTERNET"))
        assertTrue("ci.yml must verify debuggable=false in release", ci.contains("android:debuggable"))
        assertTrue("ci.yml must forbid debug signing on release", ci.contains("Android Debug"))
        assertTrue("ci.yml must generate SHA256SUMS.txt", ci.contains("SHA256SUMS.txt"))
    }
}
