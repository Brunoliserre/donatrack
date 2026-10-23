# Imprime el valor de una clave del objeto raíz (o del primero de un arreglo raíz), ignorando las claves anidadas.
# Uso: awk -v nivel=1 -v clave=id -f json-raiz.awk   (nivel 1: objeto; nivel 2: primer objeto de un arreglo)
# Devuelve texto sin comillas o el número tal cual; nada si la clave no está o vale null.
BEGIN { RS = "\001" }
{
  n = length($0); prof = 0; en_cadena = 0; escape = 0; ultima = ""; acum = ""
  for (i = 1; i <= n; i++) {
    c = substr($0, i, 1)
    if (en_cadena) {
      if (escape) { escape = 0; acum = acum c }
      else if (c == "\\") { escape = 1; acum = acum c }
      else if (c == "\"") { en_cadena = 0; ultima = acum }
      else acum = acum c
      continue
    }
    if (c == "\"") { en_cadena = 1; acum = ""; continue }
    if (c == "{" || c == "[") { prof++; ultima = ""; continue }
    if (c == "}" || c == "]") { prof--; ultima = ""; continue }
    if (c == ",") { ultima = ""; continue }
    if (c == ":" && ultima == clave && prof == nivel) {
      resto = substr($0, i + 1)
      if (match(resto, /^[ \t\r\n]*"([^"\\]|\\.)*"/)) {          # texto
        v = substr(resto, 1, RLENGTH); sub(/^[ \t\r\n]*"/, "", v); sub(/"$/, "", v); print v; exit
      }
      if (match(resto, /^[ \t\r\n]*-?[0-9]+(\.[0-9]+)?/)) {      # número
        v = substr(resto, 1, RLENGTH); gsub(/[ \t\r\n]/, "", v); print v; exit
      }
      exit                                                         # null, objeto o arreglo: no hay valor simple
    }
  }
}
