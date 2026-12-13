# StreamFlix – Sistema de recomendación de películas

Trabajo final del curso **Inteligencia Artificial con Aprendizaje Automático en Java**

Proyecto en Java puro (sin librerías externas) que, con datos ficticios, construye y compara:

| Técnica / Enfoque | Clase Principal |
| :--- | :--- |
| Sistema actual de StreamFlix (ranking general) | `SistemaActual` |
| Filtrado colaborativo (usuarios similares, Pearson + *k* vecinos) | `ModeloColaborativo` |
| Filtrado por contenido (género, década, duración, calidad) | `ModeloContenido` |
| Árbol de decisión ID3 multirrama (entropía y ganancia de información), con recorridos *pre-order* y *post-order* | `ArbolDecision` |
| Árbol de decisión binario (*¿atributo = valor?*) | `ArbolBinario` |
| K-Means: aprendizaje no supervisado para agrupar usuarios | `KMeans` |
| Modelo híbrido (propuesto) | `Recomendador` |
| Recursividad (árbol, taxonomía, *merge sort*) | `ArbolDecision`, `Taxonomia`, `Ordenamiento` |
| Validación cruzada *5-fold* y simulación A/B | `Evaluador` |

## Página web

Al ejecutar el programa se genera `web/data.js`. Abre `web/index.html` con doble clic para ver los resultados en el navegador (gráficos, tablas, árbol, K-Means y un selector de usuarios para comparar recomendaciones).

## Estructura

```text
src/main/java/streamflix/   código fuente
data/                       datos ficticios generados (CSV)
salida/                     resultados de la última ejecución
docs/                       diagramas
web/                        página web (index.html y data.js)
.github/workflows/java.yml  ejecución automática en GitHub Actions
```

## Autor

**Eyfri Belén Saico Camones** – Ingeniería de Software con Inteligencia Artificial, SENATI.

