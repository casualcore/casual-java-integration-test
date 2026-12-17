# Harbor image registry installation (optional)

Harbor is an image registry which can also be configured as a mirror to cache images locally, reducing network traffic
during builds.

[https://goharbor.io/](https://goharbor.io/)

It is not required to run the integration tests, though it does significantly improve the speed of build pipelines.

The following describes an example installation and configuration of harbor within microk8s. 

## microk8s configuration

### Harbor installation
Enable the following additional addons.
```shell
microk8s enable metallb
microk8s enable ingress
```

Install harbor using helm:
```shell
microk8s helm3 repo add harbor https://helm.goharbor.io
microk8s helm3 repo update
microk8s helm3 install harbor harbor/harbor \
--namespace harbor-system \
--create-namespace \
--set expose.type=ingress \
--set expose.ingress.hosts.core=harbor.local \
--set externalURL=https://harbor.local
```

Determine the ingress ip for the harbor instance.

```shell
kubectl -n harbor-system get ingress
```

add harbor.local to /etc/hosts with external ip shown above e.g:

```
10.64.140.1 harbor.local
```

### Mirror configuration

Login to harbor https://harbor.local (default credentials -> `admin/Harbor12345`) 

Create registry endpoints for each of the following, (testing each connection during creation):

* `hub.docker.com` - docker hub
* `quay.io` - redhat quay
* `gcr.io` - google container registry
* `ghcr.io` - github container registry


Create proxy projects for each of the mirrors, naming is important as it becomes part of the url for later configuration: 
* `dockerhub-proxy-cache`
* `quay-proxy-cache`
* `ghcr-proxy-cache`
* `gcr-proxy-cache`

* Projects -> New Project
  * Name `<mirror name>`
  * Enable `Public` checkbox.
  * Toggle `Proxy Cache` option.
    * Select `<mirror registry endpoint>` from drop down.
  * Ok

Ensure microk8s containerd instance uses the proxies:

Add to `/var/snap/microk8s/current/args/certs.d/`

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

Add the harbor ingress ip to coredns to allow resolution inside the containers.

Edit the CoreDNS `ConfigMap`:

```shell
kubectl -n kube-system edit configmap coredns
```

Add hosts{} section with correct ingress ip, as with /etc/hosts file.

```shell
.:53 {
        errors
        health {
          lameduck 5s
        }
        ready
        hosts {
          10.64.140.1 harbor.local
          fallthrough
        }
        log . {
          class error
        }
        kubernetes cluster.local in-addr.arpa ip6.arpa {
          pods insecure
          fallthrough in-addr.arpa ip6.arpa
        }
        prometheus :9153
        forward . /etc/resolv.conf
        cache 30
        loop
        reload
        loadbalance
    }
```

Restart CoreDNS to apply the change immediately:

```shell
kubectl -n kube-system rollout restart deployment/coredns
kubectl -n kube-system rollout status deployment/coredns
```

Add a configmap for the harbor registry proxies to use with buildah task.

```shell
kubectl apply -f tekton/configmap/buildah-registry-config.yaml
```

The mirrors are now all configured, if you also want to use harbor as the destination for built images.

### Registry credentials for built images.

Login to harbor https://harbor.local (default credentials -> `admin/Harbor12345`)

Create a robot account in harbor with project permissions for the repositories, note the token.

Create a secret containing the permissions with an annotation for harbor.local.

e.g:
```yaml
apiVersion: v1
kind: Secret
metadata:
  name: tekton-docker-secret
  annotations:
    tekton.dev/docker-0: harbor.local:443
type: kubernetes.io/basic-auth
stringData:
  username: robot$build-bot
  password: <token>
```

Update the service account used for running pipelines - e.g. adding the tekton docker secret.

```shell
kubectl edit sa default
```

Add the secret to the yaml:

```yaml
apiVersion: v1
kind: ServiceAccount
metadata:
  creationTimestamp: "2026-11-26T09:36:22Z"
  name: default
  namespace: default
  resourceVersion: "562893"
  uid: e13da064-6a20-4273-bdee-73e44c6e2204
secrets:
- name: tekton-docker-secret
```

Tekton tasks will now when run, use this secret when publishing images to the harbor registry.