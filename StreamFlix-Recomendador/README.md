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

## Requisitos
- JDK 17 o superior (`java -version` y `javac -version` deben funcionar).

## Cómo ejecutarlo
**Linux / macOS / Git Bash**
```bash
./run.sh
```
**Windows (CMD o PowerShell)**
```bat
run.bat
```
**A mano**
```bash
mkdir out
javac -encoding UTF-8 -d out src/main/java/streamflix/*.java
java -cp out streamflix.Main
```

Al terminar se crean `salida/resultados.txt` y los CSV en `data/` (películas, usuarios y calificaciones ficticias).

## Estructura
```
src/main/java/streamflix/   código fuente
data/                       datos ficticios generados (CSV)
salida/                     resultados de la última ejecución
docs/                       diagramas
.github/workflows/java.yml  ejecución automática en GitHub Actions
```

## Autor
Eyfri Belén Saico Camones – Ingeniería de Software con Inteligencia Artificial, SENATI.

## Cómo subirlo a GitHub
1. Crea un repositorio vacío en https://github.com/new (por ejemplo `streamflix-recomendador`), sin README ni .gitignore.
2. En la carpeta del proyecto ejecuta:
```bash
git init
git add .
git commit -m "Sistema de recomendación StreamFlix - PIAD-428"
git branch -M main
git remote add origin https://github.com/TU_USUARIO/streamflix-recomendador.git
git push -u origin main
```
3. Entra a la pestaña **Actions** del repositorio: el flujo "Compilar y ejecutar" corre solo y deja los resultados en *Artifacts*.
