import { defineStore } from 'pinia'
import { ref } from 'vue'
import type { Dimension } from '../types'

export const useDimensionStore = defineStore('dimension', () => {
  const currentDimension = ref<Dimension | null>(null)

  function setCurrentDimension(dimension: Dimension) {
    currentDimension.value = dimension
  }

  function clearCurrentDimension() {
    currentDimension.value = null
  }

  return {
    currentDimension,
    setCurrentDimension,
    clearCurrentDimension,
  }
})
