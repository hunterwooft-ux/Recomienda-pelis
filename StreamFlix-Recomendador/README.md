# StreamFlix – Sistema de recomendación de películas en Java

Trabajo final del curso **PIAD-428 – Artificial Intelligence with Machine Learning in Java** (SENATI).

Proyecto en Java puro (sin librerías externas) que, con **datos ficticios**, construye y compara:

| Técnica | Clase |
|---|---|
| Sistema actual de StreamFlix (ranking general) | `SistemaActual` |
| Filtrado colaborativo (usuarios similares, Pearson + k vecinos) | `ModeloColaborativo` |
| Filtrado por contenido (género, década, duración, calidad) | `ModeloContenido` |
| Árbol de decisión ID3 multirrama (entropía y ganancia de información), con recorridos pre-order y post-order | `ArbolDecision` |
| Árbol de decisión binario (¿atributo = valor?) | `ArbolBinario` |
| K-Means: aprendizaje no supervisado para agrupar usuarios | `KMeans` |
| Modelo híbrido (propuesto) | `Recomendador` |
| Recursividad (árbol, taxonomía, merge sort) | `ArbolDecision`, `Taxonomia`, `Ordenamiento` |
| Validación cruzada 5-fold y simulación A/B | `Evaluador` |

## Estructura
```
src/main/java/streamflix/   código fuente
data/                       datos ficticios generados (CSV)
salida/                     resultados de la última ejecución
docs/                       diagramas
.github/workflows/java.yml  ejecución automática en GitHub Actions
```

## Autor
Eyfri Belén 
