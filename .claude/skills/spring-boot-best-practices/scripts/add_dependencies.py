#!/usr/bin/env python3
"""Agrega dependencias de Spring Initializr a un pom.xml existente, bajo demanda.

Ejemplo (cuando el usuario pide JPA / Hibernate / PostgreSQL / una entity):
  python add_dependencies.py --deps data-jpa,postgresql [--dir RUTA_DEL_PROYECTO]

Pide a https://start.spring.io el pom.xml que generaria para la misma version de
Spring Boot y Java del proyecto con esas dependencias, y copia al pom actual los
<dependency> que falten (incluidos sus starters de test). Preserva el formato del pom
y no toca las dependencias que ya existen.
"""
import argparse
import os
import re
import sys
import urllib.parse
import urllib.request

INITIALIZR = "https://start.spring.io"


def fetch(url):
    req = urllib.request.Request(url, headers={"User-Agent": "spring-boot-best-practices-skill"})
    with urllib.request.urlopen(req, timeout=60) as resp:
        return resp.read().decode("utf-8")


def tag(xml, name):
    m = re.search(rf"<{name}>\s*([^<]+?)\s*</{name}>", xml)
    return m.group(1) if m else None


def dependency_blocks(xml):
    deps = re.search(r"<dependencies>(.*?)</dependencies>", xml, re.S)
    if not deps:
        return []
    return re.findall(r"[ \t]*<dependency>.*?</dependency>", deps.group(1), re.S)


def coords(block):
    return tag(block, "groupId"), tag(block, "artifactId")


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--deps", required=True, help="ids de Initializr separados por coma, p.ej. data-jpa,postgresql")
    ap.add_argument("--dir", default=os.getcwd())
    args = ap.parse_args()

    pom_path = os.path.join(os.path.abspath(args.dir), "pom.xml")
    if not os.path.exists(pom_path):
        sys.exit(f"No existe {pom_path}")
    pom = open(pom_path, encoding="utf-8").read()

    parent = re.search(r"<parent>(.*?)</parent>", pom, re.S)
    boot = tag(parent.group(1), "version") if parent else None
    java = tag(pom, "java.version") or "25"
    if not boot:
        sys.exit("No se encontro la version de Spring Boot en <parent> del pom.xml")

    params = {"type": "maven-project", "bootVersion": boot, "javaVersion": java, "dependencies": args.deps}
    generated = fetch(f"{INITIALIZR}/pom.xml?{urllib.parse.urlencode(params)}")

    existing = {coords(b) for b in dependency_blocks(pom)}
    to_add = [b for b in dependency_blocks(generated) if coords(b) not in existing]

    if not to_add:
        print("Nada que agregar: todas las dependencias ya estan en el pom.xml")
        return

    # Inserta antes del cierre del <dependencies> principal (no el de dependencyManagement).
    dm = re.search(r"<dependencyManagement>.*?</dependencyManagement>", pom, re.S)
    closes = [m for m in re.finditer(r"\n[ \t]*</dependencies>", pom)]
    target = next((m for m in closes if not (dm and dm.start() < m.start() < dm.end())), None)
    if not target:
        sys.exit("No se encontro la seccion <dependencies> del pom.xml")
    insertion = "".join("\n" + b.strip("\n") for b in to_add)
    pom = pom[: target.start()] + insertion + pom[target.start():]
    open(pom_path, "w", encoding="utf-8").write(pom)

    for b in to_add:
        g, a = coords(b)
        print(f"agregada: {g}:{a}" + (" (" + tag(b, "scope") + ")" if tag(b, "scope") else ""))


if __name__ == "__main__":
    main()
