package com.termux.shared.termux;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public class TermuxLinksTest {

    private static final String[][] PUBLIC_MODERN_TERMUX_REPOS = new String[][] {
        { "Modern Termux", "https://github.com/Furkan00487/modern-termux" },
        { "Modern Termux Advanced", "https://github.com/Furkan00487/modern-termux-advanced" },
        { "Modern Termux TV", "https://github.com/Furkan00487/modern-termux-tv" },
        { "Modern Termux:MOTD", "https://github.com/Furkan00487/modern-termux-motd" }
    };

    @Test
    public void testNullContextHandling() {
        assertEquals("null", TermuxUtils.getImportantLinksMarkdownString(null));
        assertEquals("null", TermuxUtils.getReportIssueMarkdownString(null));
    }

    @Test
    public void testUpstreamLabelsAreNotMaskedAsModernTermux() {
        assertEquals("Termux", TermuxConstants.TERMUX_UPSTREAM_APP_NAME);
        assertEquals("Termux Site", TermuxConstants.TERMUX_SITE);
        assertEquals("Termux Docs", TermuxConstants.TERMUX_DOCS);
        assertEquals("https://termux.dev/docs", TermuxConstants.TERMUX_DOCS_URL);
        assertEquals("https://termux.dev/docs", TermuxConstants.TERMUX_WIKI_URL);
        assertEquals("https://wiki.termux.com/wiki/Main_Page", TermuxConstants.TERMUX_LEGACY_WIKI_URL);
        assertEquals("https://wiki.termux.com/wiki/Touch_Keyboard#Extra_Keys_Row", TermuxConstants.TERMUX_LEGACY_WIKI_TOUCH_KEYBOARD_URL);
        assertEquals("https://github.com/termux/termux-app", TermuxConstants.TERMUX_GITHUB_REPO_URL);
        assertEquals("https://github.com/termux/termux-packages/wiki", TermuxConstants.TERMUX_PACKAGES_GITHUB_WIKI_REPO_URL);
    }

    @Test
    public void testImportantLinksIncludeAllPublicVariantsWithIssuesAndReleases() {
        String links = TermuxUtils.getImportantLinksMarkdownString();

        assertTrue(links.contains("### Modern Termux (GitHub)"));
        for (String[] repo : PUBLIC_MODERN_TERMUX_REPOS) {
            String name = repo[0];
            String url = repo[1];
            assertTrue("Missing repo link for " + name, links.contains("[" + name + "](" + url + ")"));
            assertTrue("Missing issues link for " + name, links.contains("[" + name + " Issues](" + url + "/issues)"));
            assertTrue("Missing releases link for " + name, links.contains("[" + name + " Releases](" + url + "/releases)"));
        }

        assertFalse(links.contains("modern-termux-gamepad"));
        assertFalse(links.contains("Modern Termux:Gamepad"));

        assertTrue(links.contains("### Upstream Termux (GitHub)"));
        assertTrue(links.contains("[Termux (Upstream)](https://github.com/termux/termux-app)"));
        assertTrue(links.contains("[Termux Docs (termux.dev/docs)](https://termux.dev/docs)"));
        assertTrue(links.contains("[Termux Wiki (Deprecated - wiki.termux.com)](https://wiki.termux.com/wiki/Main_Page)"));
        assertTrue(links.contains("[termux-packages (GitHub Wiki)](https://github.com/termux/termux-packages/wiki)"));

        assertFalse(links.contains("wiki.termux.dev"));
        assertFalse(links.contains("[Modern Termux](https://github.com/termux/termux-app)"));
        assertFalse(links.contains("[Modern Termux Wiki](https://wiki.termux.com)"));
        assertFalse(links.contains("[Modern Termux](https://github.com/termux/termux-app/wiki)"));
    }

    @Test
    public void testReportIssueLinksIncludeAllPublicModernTermuxVariantsOnly() {
        String report = TermuxUtils.buildReportIssueMarkdownString("Report details");

        assertTrue(report.contains("### GitHub Issues for Modern Termux"));
        for (String[] repo : PUBLIC_MODERN_TERMUX_REPOS) {
            assertTrue("Missing issues link for " + repo[0], report.contains("[" + repo[0] + "](" + repo[1] + "/issues)"));
        }

        assertFalse(report.contains("modern-termux-gamepad"));
        assertFalse(report.contains("Modern Termux:Gamepad"));
        assertTrue(report.contains("[Termux (Upstream)](https://github.com/termux/termux-app/issues)"));
        assertFalse(report.contains("[Modern Termux](https://github.com/termux/termux-app/issues)"));
    }

    @Test
    public void testGetSiblingModernTermuxReposExcludesActiveRepo() {
        List<TermuxUtils.ModernTermuxRepo> siblings = TermuxUtils.getSiblingModernTermuxRepos();

        assertEquals(3, siblings.size());
        Set<String> urls = new HashSet<>();
        for (TermuxUtils.ModernTermuxRepo repo : siblings) {
            assertFalse(repo.name.trim().isEmpty());
            assertFalse(repo.url.trim().isEmpty());
            assertNotEquals(TermuxConstants.MODERN_TERMUX_GITHUB_REPO_URL, repo.url);
            assertFalse(repo.url.contains("modern-termux-gamepad"));
            urls.add(repo.url);
        }
        assertEquals(3, urls.size());
    }

    @Test
    public void testGetSiblingModernTermuxReposByActiveUrlCoversAllVariants() {
        List<String> allUrls = Arrays.asList(
            TermuxConstants.MODERN_TERMUX_STANDARD_GITHUB_REPO_URL,
            TermuxConstants.MODERN_TERMUX_ADVANCED_GITHUB_REPO_URL,
            TermuxConstants.MODERN_TERMUX_TV_GITHUB_REPO_URL,
            TermuxConstants.MODERN_TERMUX_MOTD_GITHUB_REPO_URL
        );

        for (String activeUrl : allUrls) {
            List<TermuxUtils.ModernTermuxRepo> siblings = TermuxUtils.getSiblingModernTermuxRepos(activeUrl);
            assertEquals("Expected 3 siblings for " + activeUrl, 3, siblings.size());
            Set<String> siblingUrls = new HashSet<>();
            for (TermuxUtils.ModernTermuxRepo sibling : siblings) {
                siblingUrls.add(sibling.url);
            }
            assertFalse("Active repo must be excluded: " + activeUrl, siblingUrls.contains(activeUrl));
            for (String otherUrl : allUrls) {
                if (!otherUrl.equals(activeUrl)) {
                    assertTrue("Missing sibling " + otherUrl + " for " + activeUrl, siblingUrls.contains(otherUrl));
                }
            }
        }

        List<TermuxUtils.ModernTermuxRepo> allForUnknown = TermuxUtils.getSiblingModernTermuxRepos("https://example.com/other");
        assertEquals(4, allForUnknown.size());
    }

    @Test
    public void testModernTermuxRepoValueSemantics() {
        TermuxUtils.ModernTermuxRepo a = new TermuxUtils.ModernTermuxRepo("Modern Termux", "https://github.com/Furkan00487/modern-termux");
        TermuxUtils.ModernTermuxRepo b = new TermuxUtils.ModernTermuxRepo("Modern Termux", "https://github.com/Furkan00487/modern-termux");
        TermuxUtils.ModernTermuxRepo c = new TermuxUtils.ModernTermuxRepo("Modern Termux TV", "https://github.com/Furkan00487/modern-termux-tv");

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, c);
        assertTrue(a.toString().contains("Modern Termux"));
        assertTrue(a.toString().contains("https://github.com/Furkan00487/modern-termux"));
    }
}
