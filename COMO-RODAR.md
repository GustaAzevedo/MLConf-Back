# Como rodar o MLConf no seu computador

Você não precisa saber programar. Tudo roda no seu computador, e só ele consegue abrir o sistema.

## Primeira vez

1. **Instale o Docker Desktop:** baixe em [docker.com](https://www.docker.com/products/docker-desktop/), instale e abra. Espere aparecer que ele está em execução (*running*).
2. **Baixe o projeto:** nesta página do GitHub, clique em **Code** e em **Download ZIP**. Extraia o arquivo em uma pasta.
3. **Inicie:** no Windows, dê dois cliques em `start.bat`. No Mac ou Linux, abra o terminal na pasta e rode `sh start.sh`.

A primeira vez precisa de internet e leva alguns minutos. No fim, o sistema abre em <http://localhost:8088>.

> O Windows pode avisar que o arquivo veio da internet. Ele é um texto curto: para conferir o que faz, abra no Bloco de Notas `start.bat` e `scripts/start.ps1`.

## Como usar

1. Em **Importação**, escolha a planilha e clique em **Importar lista**. Os códigos ficam na coluna A e os motivos na coluna C, a partir da linha 2. Se quiser só testar, clique em **Baixar exemplo**.
2. Em **Scanner**, bipe ou digite cada código e aperte Enter.
3. Acompanhe os totais: conferidos, faltantes e excedentes.
4. Clique em **Finalizar conferência**. O que não foi bipado vira faltante, e a conferência não reabre.

## Dia a dia

| Para | Windows | Mac ou Linux |
|---|---|---|
| Abrir | `start.bat` | `sh start.sh` |
| Parar | `stop.bat` | `sh stop.sh` |

Seus dados continuam salvos depois de parar ou reiniciar o computador.

**Guarde o arquivo `.env`**, criado na primeira vez: ele tem a senha do banco. Se mudar o projeto de pasta, leve esse arquivo junto.

## Se algo der errado

| O que aparece | O que fazer |
|---|---|
| Falta o Docker Desktop | Instale pelo passo 1 e rode de novo |
| O Docker Desktop está fechado | Abra o programa, espere ficar em execução e rode de novo |
| `port is already allocated` | Abra o `.env` no Bloco de Notas, troque `8088` por outro número, como `8090`, e rode de novo |
| O servidor não respondeu | Rode o `start.bat` de novo |

## Apagar tudo

Este comando remove o sistema **e apaga todas as conferências salvas, sem volta**. Rode no terminal, na pasta do projeto:

```
docker compose down --volumes
```
