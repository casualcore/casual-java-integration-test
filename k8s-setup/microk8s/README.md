# microk8s Setup

See https://microk8s.io/ for the latest installation instructions.

The following worked on ubuntu LTS 24.

## Install

```shell
sudo snap install microk8s --classic
```

Start microk8s.

```shell
microk8s start
```

### kubectl
Needed to add kubectl snap before it would connect on integration tests.

```shell
sudo snap install kubectl --classic
```

Configure kubectl access:

```shell
microk8s config > ~/.kube/config
microk8s kubectl config view --raw > ~/.kube/config
```

Needed to add namespace to config file.

```shell
kubectl config set-context --current --namespace default
```

## Stop / Start

Stop:
```shell
microk8s stop
```

Start:
```shell
microk8s start
```

## Registry

You must enable the registry plugin and [Enable insecure registry pull](#enable-insecure-registry-pull)

```shell
microk8s enable registry
```

### Enable insecure registry pull.

Replace the registry host and port with your configuration.

```shell
sudo mkdir -p /var/snap/microk8s/current/args/certs.d/192.168.68.106:32000
sudo touch /var/snap/microk8s/current/args/certs.d/192.168.68.106:32000/hosts.toml
```

```toml
# /var/snap/microk8s/current/args/certs.d/192.168.68.106:32000/hosts.toml
server = "http://192.168.68.106:32000"

[host."http://192.168.68.106:32000"]
capabilities = ["pull", "resolve"]
```

Restart microk8s for the change to take effect.

```shell
microk8s stop
microk8s start
```

### Change Host IP

If you change your IP address, you will need to update these settings accordingly.
You will also need to update your certificates as well as refresh your kubectl config.

```shell
sudo microk8s refresh-certs -e ca.crt
```

## Dashboard

If you want to use the dashboard, enable the following plugin:

```shell
microk8s enable dashboard
```


## Habor installation

microk8s enable metallb
microk8s enable ingress

microk8s helm3 repo add harbor https://helm.goharbor.io
microk8s helm3 repo update
microk8s helm3 install harbor harbor/harbor \
--namespace harbor-system \
--create-namespace \
--set expose.type=ingress \
--set expose.ingress.hosts.core=harbor.local \
--set externalURL=https://harbor.local

kubectl -n harbor-system get ingress

add harbor.local to /etc/hosts with external ip shown above

Login to harbor and create proxy projects for each of the mirrors:
docker.io
quay.io
gcr.io
ghcr.io

Add to /var/snap/microk8s/current/args/certs.d/

`_default/hosts.toml`
```toml
[host."https://harbor.local:443/v2/dockerhub-proxy-cache"]
  capabilities = ["pull","resolve"]
  override_path = true
  skip_verify = true

[host."https://harbor.local:443/v2/quay-proxy-cache"]
  capabilities = ["pull","resolve"]
  override_path = true
  skip_verify = true

[host."https://harbor.local:443/v2/ghcr-proxy-cache"]
  capabilities = ["pull","resolve"]
  override_path = true
  skip_verify = true

[host."https://harbor.local:443/v2/gcr-proxy-cache"]
  capabilities = ["pull","resolve"]
  override_path = true
  skip_verify = true
```

test:
microk8s ctr --debug image pull --hosts-dir "/var/snap/microk8s/current/args/certs.d/" quay.io/wildfly/wildfly:39.0.1.Final-2-jdk21