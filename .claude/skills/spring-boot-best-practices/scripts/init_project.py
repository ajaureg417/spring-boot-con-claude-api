#!/usr/bin/env python3
"""Genera un proyecto Spring Boot desde la herramienta oficial https://start.spring.io.

Reglas que aplica (ver SKILL.md):
  - Maven, packaging jar, Java 25, configuracion application.properties
  - Spring Boot: la ultima version estable (sin SNAPSHOT/M/RC) >= 4.1.2 publicada en Initializr
  - groupId  = com.alexis.course.claude.springboot
  - artifactId = nombre del directorio del workspace
  - package  = com.alexis.course.claude.springboot.{artifactId saneado}.app
  - dependencias base: web, validation, springdoc-openapi, devtools, actuator
    (+ thymeleaf con --thymeleaf, + data-jpa y postgresql SOLO con --jpa)
  - incluye Maven Wrapper (.mvn/, mvnw, mvnw.cmd)
  - crea los packages base: models, dto, mappers, repositories, services, controllers, exceptions

Uso:
  python init_project.py [--dir RUTA] [--boot-version X.Y.Z] [--thymeleaf] [--jpa] [--force]

Para agregar JPA/PostgreSQL u otras dependencias a un proyecto ya creado usa add_dependencies.py.

No sobrescribe archivos existentes salvo con --force.
"""
import argparse
import io
import json
import os
import re
import stat
import sys
import urllib.parse
import urllib.request
import zipfile

INITIALIZR = "https://start.spring.io"
GROUP_ID = "com.alexis.course.claude.springboot"
JAVA_VERSION = "25"
MIN_BOOT = (4, 1, 2)
BASE_DEPS = ["web", "validation", "springdoc-openapi", "devtools", "actuator"]
JPA_DEPS = ["data-jpa", "postgresql"]  # solo bajo demanda
LAYER_PACKAGES = ["models", "dto", "mappers", "repositories", "services", "controllers", "exceptions"]


def fetch(url, accept=None):
    req = urllib.request.Request(url, headers={"User-Agent": "spring-boot-best-practices-skill"})
    if accept:
        req.add_header("Accept", accept)
    with urllib.request.urlopen(req, timeout=60) as resp:
        return resp.read()


def long_path(p):
    """En Windows, prefijo \\\\?\\ para escribir rutas de mas de 260 caracteres (MAX_PATH)."""
    p = os.path.abspath(p)
    if os.name == "nt" and not p.startswith("\\\\?\\"):
        return "\\\\?\\" + p
    return p


def parse_version(v):
    m = re.match(r"^(\d+)\.(\d+)\.(\d+)$", v)
    return tuple(int(x) for x in m.groups()) if m else None  # None => SNAPSHOT / M / RC


def pick_boot_version(meta, requested):
    available = [v["id"] for v in meta["bootVersion"]["values"]]
    if requested:
        if requested not in available:
            sys.exit(f"Spring Boot {requested} no esta disponible en Initializr. Disponibles: {available}")
        return requested
    stable = [(parse_version(v), v) for v in available if parse_version(v)]
    stable = [(t, v) for t, v in stable if t >= MIN_BOOT]
    if not stable:
        sys.exit(f"No hay version estable >= {'.'.join(map(str, MIN_BOOT))} en Initializr: {available}")
    return max(stable)[1]


def package_segment(artifact_id):
    """'2-spring-di' -> 'springdi', 'My_Api' -> 'myapi'. Un segmento de package Java valido."""
    seg = re.sub(r"[^a-z0-9]", "", artifact_id.lower())
    seg = seg.lstrip("0123456789")
    if not seg:
        sys.exit(f"No se puede derivar un package valido de '{artifact_id}'")
    return seg


def application_name(artifact_id):
    words = [w for w in re.split(r"[^A-Za-z0-9]+", artifact_id) if w]
    while words and words[0].isdigit():
        words.pop(0)
    name = "".join(w[:1].upper() + w[1:] for w in words) or "Main"
    name = name.lstrip("0123456789") or "Main"
    return name if name.endswith("Application") else name + "Application"


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--dir", default=os.getcwd(), help="directorio del workspace (default: cwd)")
    ap.add_argument("--boot-version", help="fuerza una version concreta de Spring Boot")
    ap.add_argument("--thymeleaf", action="store_true", help="agrega Thymeleaf para monolito Spring Web")
    ap.add_argument("--jpa", action="store_true", help="agrega Spring Data JPA + PostgreSQL (solo si se pide)")
    ap.add_argument("--force", action="store_true", help="sobrescribe archivos existentes")
    args = ap.parse_args()

    target = os.path.abspath(args.dir)
    os.makedirs(target, exist_ok=True)
    artifact_id = os.path.basename(target.rstrip("\\/"))
    pkg = f"{GROUP_ID}.{package_segment(artifact_id)}.app"

    meta = json.loads(fetch(INITIALIZR, "application/vnd.initializr.v2.2+json"))
    java_ids = [v["id"] for v in meta["javaVersion"]["values"]]
    if JAVA_VERSION not in java_ids:
        sys.exit(f"Java {JAVA_VERSION} no esta disponible en Initializr: {java_ids}")
    boot = pick_boot_version(meta, args.boot_version)

    deps = list(BASE_DEPS) + (["thymeleaf"] if args.thymeleaf else []) + (JPA_DEPS if args.jpa else [])
    known = {d["id"] for g in meta["dependencies"]["values"] for d in g["values"]}
    missing = [d for d in deps if d not in known]
    if missing:
        sys.exit(f"Dependencias no encontradas en Initializr: {missing}")

    params = {
        "type": "maven-project",
        "language": "java",
        "bootVersion": boot,
        "javaVersion": JAVA_VERSION,
        "packaging": "jar",
        "configurationFileFormat": "properties",
        "groupId": GROUP_ID,
        "artifactId": artifact_id,
        "name": artifact_id,
        "description": f"{artifact_id} - Spring Boot API",
        "packageName": pkg,
        "applicationName": application_name(artifact_id),
        "dependencies": ",".join(deps),
    }
    url = f"{INITIALIZR}/starter.zip?{urllib.parse.urlencode(params)}"
    data = fetch(url)

    written, skipped = 0, []
    with zipfile.ZipFile(io.BytesIO(data)) as zf:
        for info in zf.infolist():
            if info.is_dir():
                continue
            dest = os.path.normpath(os.path.join(target, info.filename))
            if not dest.startswith(target):
                continue  # proteccion contra rutas fuera del destino
            if os.path.exists(dest) and not args.force:
                skipped.append(info.filename)
                continue
            os.makedirs(long_path(os.path.dirname(dest)), exist_ok=True)
            with open(long_path(dest), "wb") as fh:
                fh.write(zf.read(info))
            written += 1

    mvnw = os.path.join(target, "mvnw")
    if os.path.exists(mvnw):
        os.chmod(mvnw, os.stat(mvnw).st_mode | stat.S_IXUSR | stat.S_IXGRP | stat.S_IXOTH)

    pkg_dir = os.path.join(target, "src", "main", "java", *pkg.split("."))
    for p in LAYER_PACKAGES:
        os.makedirs(long_path(os.path.join(pkg_dir, p)), exist_ok=True)
    if args.thymeleaf:
        for d in ["templates/layouts", "templates/fragments", "static/css"]:
            os.makedirs(long_path(os.path.join(target, "src", "main", "resources", *d.split("/"))), exist_ok=True)

    print(json.dumps({
        "directory": target,
        "groupId": GROUP_ID,
        "artifactId": artifact_id,
        "package": pkg,
        "applicationClass": params["applicationName"],
        "springBoot": boot,
        "java": JAVA_VERSION,
        "dependencies": deps,
        "filesWritten": written,
        "filesSkipped": skipped,
        "initializrUrl": url,
    }, indent=2))


if __name__ == "__main__":
    main()
