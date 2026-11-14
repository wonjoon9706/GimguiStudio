#!/usr/bin/env bash
set -euo pipefail
cd "$HOME/potquest-quiz"
umask 077
read -r odii_key
odii_key=${odii_key%$'\r'}
[ -n "$odii_key" ] || { echo "Missing Odii key"; exit 1; }
[ -s .env ] || { echo "Existing server .env required"; exit 1; }
cp -a .env ".env.backup-$(date +%Y%m%d-%H%M%S)"
# Never echo credentials; preserve existing OpenAI configuration.
printf '%s' "$odii_key" | python3 -c 'import pathlib,sys
p=pathlib.Path(".env")
lines=p.read_text().splitlines()
updates={"ODII_SERVICE_KEY":sys.stdin.read(),"PUBLIC_DEMO":"true","USAGE_FILE":"/data/usage.json","MAX_GENERATIONS":"100","MAX_DAILY_GENERATIONS":"30","TRUST_PROXY":"true"}
lines=[line for line in lines if line.split("=",1)[0] not in updates]
p.write_text("\n".join(lines+[k+"="+v for k,v in updates.items()])+"\n")
p.chmod(0o600)'
unset odii_key
mkdir -p data
if [ ! -e data/usage.json ]; then
  printf '%s\n' '{"version":1,"total":20,"day":"","daily":0,"odii":0,"clients":{}}' > data/usage.json
fi
sudo chown -R 1000:1000 data
sudo chmod 700 data
sudo chmod 600 data/usage.json
sudo docker build -t potquest-quiz:public .
backup="potquest-quiz-backup-$(date +%s)"
sudo docker stop potquest-quiz
sudo docker rename potquest-quiz "$backup"
rollback() {
  sudo docker rm -f potquest-quiz >/dev/null 2>&1 || true
  sudo docker rename "$backup" potquest-quiz
  sudo docker start potquest-quiz >/dev/null
  echo "Deployment failed; previous container restored."
}
trap rollback ERR
sudo docker run -d --name potquest-quiz --restart unless-stopped --memory 256m --cpus 1 --pids-limit 100 --read-only --tmpfs /tmp:rw,noexec,nosuid,size=16m --cap-drop ALL --security-opt no-new-privileges --env-file "$HOME/potquest-quiz/.env" -v "$HOME/potquest-quiz/data:/data" -p 127.0.0.1:8787:8787 --log-opt max-size=5m --log-opt max-file=2 potquest-quiz:public >/dev/null
ready=false
for attempt in $(seq 1 15); do
  if curl -fsS --max-time 2 http://127.0.0.1:8787/health | grep -q '"protection":"durable-limits-v1"'; then ready=true; break; fi
  sleep 1
done
[ "$ready" = true ]
trap - ERR
echo "Deployment healthy. Previous container retained as $backup."
