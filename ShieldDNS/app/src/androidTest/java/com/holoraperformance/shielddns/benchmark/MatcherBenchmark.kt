package com.holoraperformance.shielddns.benchmark

import androidx.benchmark.junit4.BenchmarkRule
import androidx.benchmark.junit4.measureRepeated
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.holoraperformance.shielddns.core.matcher.BloomFilter
import com.holoraperformance.shielddns.core.matcher.DomainMatcher
import com.holoraperformance.shielddns.core.matcher.DomainTrie
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Jetpack Microbenchmarks for the blocking engine hot paths. Run on a physical
 * device with `./gradlew :app:connectedReleaseAndroidTest`.
 *
 * The synthetic list size (100k) keeps CI runs quick; bump [LIST_SIZE] to 1M/5M
 * locally to validate the spec's larger-list lookup targets.
 */
@RunWith(AndroidJUnit4::class)
class MatcherBenchmark {

    @get:Rule val benchmarkRule = BenchmarkRule()

    private val domains: List<String> = buildList {
        for (i in 0 until LIST_SIZE) add("host$i.block$i.example$i.com")
    }

    private val trie: DomainTrie = DomainTrie().apply { build(domains.asSequence()) }
    private val bloom: BloomFilter = BloomFilter.create(LIST_SIZE.toLong(), 0.0001).apply {
        domains.forEach { put(it) }
    }
    private val matcher: DomainMatcher = DomainMatcher().apply { buildStatic(domains) }

    @Test
    fun trieBuild() {
        benchmarkRule.measureRepeated {
            val t = DomainTrie()
            t.build(domains.asSequence())
        }
    }

    @Test
    fun trieLookupHit() {
        var i = 0
        benchmarkRule.measureRepeated {
            trie.contains(domains[i % domains.size])
            i++
        }
    }

    @Test
    fun trieLookupMiss() {
        var i = 0
        benchmarkRule.measureRepeated {
            trie.contains("absent$i.example.org")
            i++
        }
    }

    @Test
    fun bloomCheck() {
        var i = 0
        benchmarkRule.measureRepeated {
            bloom.mightContain("absent$i.example.org")
            i++
        }
    }

    @Test
    fun matcherCleanDomain() {
        var i = 0
        benchmarkRule.measureRepeated {
            // Clean domain: Bloom prefilter should fast-reject without the Trie.
            matcher.isBlocked("clean$i.safeexample.org")
            i++
        }
    }

    companion object {
        private const val LIST_SIZE = 100_000
    }
}
