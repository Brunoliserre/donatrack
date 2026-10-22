# Carga el .env sin pisar las variables que ya vengan definidas desde la terminal.
# Quita los CR por si el .env se creó en Windows. Uso: source scripts/_env.sh (desde la raíz del repo).
[ -f .env ] || { echo "Falta el archivo .env (ver .env.example)." >&2; exit 1; }
while IFS='=' read -r clave valor; do
  [[ "$clave" =~ ^[A-Za-z_][A-Za-z0-9_]*$ ]] || continue
  if [ -z "${!clave+x}" ]; then export "$clave=$valor"; fi
done < <(tr -d '\r' < .env)
