package com.example.greentracecapstone.ar.placement

import com.example.greentracecapstone.ar.model.PlacementState

sealed class PlacementResult {
    data class Success(val state: PlacementState) : PlacementResult()
    data class Error(val reason: PlacementError) : PlacementResult()
}

enum class PlacementError {
    NO_MARKER,
    ALREADY_PLACED,
    NO_TREES_TO_EXTEND
}
