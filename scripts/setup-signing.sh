#!/data/data/com.termux/files/usr/bin/bash
# Jalankan sekali di Termux. Membuat kunci tanda tangan APK dan menyimpannya sebagai secret GitHub.
set -euo pipefail
REPO="tirtaargi-crypto/human-daily"
DIR="$HOME/huly-keys"

pkg install -y openjdk-17 gh

mkdir -p "$DIR"
chmod 700 "$DIR"
if [ ! -f "$DIR/huly.p12" ]; then
  (umask 077; head -c 48 /dev/urandom | base64 | tr -dc 'A-Za-z0-9' | cut -c1-32 | tr -d '\n' > "$DIR/password.txt")
  keytool -genkeypair -keystore "$DIR/huly.p12" -storetype PKCS12 \
    -storepass:file "$DIR/password.txt" -alias huly \
    -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=danrey"
else
  echo "Kunci sudah ada di $DIR, dipakai lagi."
fi

gh auth status > /dev/null 2>&1 || gh auth login --hostname github.com --git-protocol https --web --scopes workflow
base64 -w0 "$DIR/huly.p12" | gh secret set KEYSTORE_BASE64 --repo "$REPO"
gh secret set KEYSTORE_PASSWORD --repo "$REPO" < "$DIR/password.txt"

# Jalankan lagi workflow supaya rilis pertama langsung dibuat.
gh workflow run android.yml --repo "$REPO" --ref main

echo
echo "Selesai. Simpan salinan folder $DIR di tempat pribadi (mis. Drive pribadi)."
echo "Kalau kunci hilang, aplikasi yang sudah terpasang tidak bisa di-update lagi."
echo "Jangan pernah commit atau kirim isi folder itu ke siapa pun."
