package com.example

import com.example.domain.model.CatalogGroup
import com.example.domain.model.Product
import com.example.ui.components.GroupBarMorphMath
import com.example.ui.components.GroupHierarchyIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CollapsibleGroupBarTest {

    private fun product(id: String, groupId: String?) = Product(
        id = id,
        name = "Producto $id",
        primaryPrice = 10.0,
        groupId = groupId
    )

    @Test
    fun hierarchyIndex_countsProductsRecursivelyAcrossNestedSubgroups() {
        val groups = listOf(
            CatalogGroup(id = "work", name = "Work", sortOrder = 1, parentId = null),
            CatalogGroup(id = "streaming", name = "Streaming", sortOrder = 2, parentId = "work"),
            CatalogGroup(id = "music", name = "Music", sortOrder = 3, parentId = "streaming"),
            CatalogGroup(id = "games", name = "NS Games", sortOrder = 4, parentId = null),
            CatalogGroup(id = "empty", name = "Personas", sortOrder = 5, parentId = null)
        )
        val products = listOf(
            product("p1", "work"),
            product("p2", "streaming"),
            product("p3", "music"),
            product("p4", "games"),
            product("p5", null)
        )

        val index = GroupHierarchyIndex.build(groups, products)

        assertEquals(listOf("work", "games", "empty"), index.rootGroups.map { it.id })
        assertEquals(5, index.totalCount)
        assertEquals(3, index.recursiveCounts["work"])
        assertEquals(2, index.recursiveCounts["streaming"])
        assertEquals(1, index.recursiveCounts["music"])
        assertEquals(1, index.recursiveCounts["games"])
        assertEquals(0, index.recursiveCounts["empty"])
    }

    @Test
    fun hierarchyIndex_resolvesRootAndSubgroupSelectionCleanly() {
        val groups = listOf(
            CatalogGroup(id = "work", name = "Work", sortOrder = 1),
            CatalogGroup(id = "stream", name = "Streaming", sortOrder = 2, parentId = "work"),
            CatalogGroup(id = "lic", name = "Licencias", sortOrder = 3, parentId = "work"),
            CatalogGroup(id = "solo", name = "Ventas", sortOrder = 4)
        )
        val index = GroupHierarchyIndex.build(groups, emptyList())

        val allSel = index.resolveSelection(null)
        assertNull(allSel.activeRootId)
        assertTrue(allSel.activeSubgroups.isEmpty())

        val rootSel = index.resolveSelection("work")
        assertEquals("work", rootSel.activeRootId)
        assertNull(rootSel.activeSubgroupId)
        assertEquals(listOf("stream", "lic"), rootSel.activeSubgroups.map { it.id })

        val subSel = index.resolveSelection("stream")
        assertEquals("work", subSel.activeRootId)
        assertEquals("stream", subSel.activeSubgroupId)
        assertEquals(listOf("stream", "lic"), subSel.activeSubgroups.map { it.id })

        val soloSel = index.resolveSelection("solo")
        assertEquals("solo", soloSel.activeRootId)
        assertTrue(soloSel.activeSubgroups.isEmpty())
    }

    @Test
    fun hierarchyIndex_handlesCyclesAndOrphansWithoutLooping() {
        val groups = listOf(
            CatalogGroup(id = "a", name = "A", parentId = "b"),
            CatalogGroup(id = "b", name = "B", parentId = "a"),
            CatalogGroup(id = "self", name = "Self", parentId = "self"),
            CatalogGroup(id = "orphan", name = "Orphan", parentId = "missing")
        )
        val products = listOf(
            product("p1", "a"),
            product("p2", "b"),
            product("p3", "self"),
            product("p4", "orphan")
        )

        val index = GroupHierarchyIndex.build(groups, products)

        assertEquals(2, index.recursiveCounts["a"])
        assertEquals(2, index.recursiveCounts["b"])
        assertEquals(1, index.recursiveCounts["self"])
        assertEquals(1, index.recursiveCounts["orphan"])
        assertTrue(index.rootGroups.any { it.id == "self" })
        assertTrue(index.rootGroups.any { it.id == "orphan" })
    }

    @Test
    fun groupBarMorphMath_transitionsSmoothlyAndStaysVisibleWithActiveGroup() {
        assertEquals(
            0f,
            GroupBarMorphMath.collapseProgress(
                coversItemVisible = true,
                coversItemOffset = 20,
                coversItemSize = 200,
                coversPassed = false,
                hasActiveGroup = false
            ),
            0.001f
        )

        val mid = GroupBarMorphMath.collapseProgress(
            coversItemVisible = true,
            coversItemOffset = -72,
            coversItemSize = 200,
            coversPassed = false,
            hasActiveGroup = false
        )
        assertTrue(mid in 0.4f..0.6f)
        assertTrue(GroupBarMorphMath.coversScale(mid) < 1f)
        assertTrue(GroupBarMorphMath.coversAlpha(mid) in 0.01f..0.99f)
        assertTrue(GroupBarMorphMath.pillReveal(mid) in 0.01f..0.99f)

        assertEquals(
            1f,
            GroupBarMorphMath.collapseProgress(
                coversItemVisible = false,
                coversItemOffset = 0,
                coversItemSize = 0,
                coversPassed = true,
                hasActiveGroup = false
            ),
            0.001f
        )
        assertEquals(
            1f,
            GroupBarMorphMath.collapseProgress(
                coversItemVisible = true,
                coversItemOffset = 100,
                coversItemSize = 200,
                coversPassed = false,
                hasActiveGroup = true
            ),
            0.001f
        )
        assertEquals(0f, GroupBarMorphMath.coversAlpha(1f), 0.001f)
        assertEquals(1f, GroupBarMorphMath.pillReveal(1f), 0.001f)
    }
}
