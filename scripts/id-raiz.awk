# Imprime el valor de la clave "id" del objeto raíz (o del primero de un arreglo raíz), ignorando los "id" anidados.
# Se pasa -v nivel=1 para un objeto, nivel=2 para un arreglo de objetos.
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
    if (c == "," ) { ultima = ""; continue }
    if (c == ":" && ultima == "id" && prof == nivel) {
      resto = substr($0, i + 1)
      if (match(resto, /^[ \t\r\n]*-?[0-9]+/)) { v = substr(resto, 1, RLENGTH); gsub(/[ \t\r\n]/, "", v); print v; exit }
    }
  }
}
