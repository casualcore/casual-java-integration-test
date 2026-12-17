# Kubernetes Setup

The following provides detailed instructions for how to run the integration tests on different
flavours of kubernetes.

* [microk8s](microk8s/README.md)
* [minikube](minikube/README.md)
* [k3s](k3s/README.md)
* KiND ?
* GitHub Actions ?
* AWS ?

## Image Registry

Current image regsitry references a local harbor instance at `harbor.local`, which is used for both mirroring and as a
registry for created images.

Installation instructions are available here: [harbor install](./harbor-registry-install.md).

Harbor installation is optional. Though if not used, or a different endpoint for harbor is used, you need to update a few
files in this repository with the correct location of the registry.

If you want you can use the following script to perform this automatically:

```shell
./updateImageRegsitry.sh 192.168.68.130:5000
```

or for minikube:

```shell
./updateImageRegistry.sh $(minikube ip)
```

