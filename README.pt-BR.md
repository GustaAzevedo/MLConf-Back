# MLConf

Conferência de pacotes para uma operação de logística. A lista esperada vem de uma planilha, cada caixa é lida, e a tela responde em letras que se leem do outro lado do galpão.

*[Read in English](README.md)*

![Gravação de uma conferência. Os códigos são lidos um depois do outro, e a tela fica vermelha quando um pacote não está na lista](images/check-pt.gif)

As telas existem em português e inglês e funcionam no celular. Este repositório tem a API e sobe o sistema inteiro. As telas ficam em [ml-conferencia](https://github.com/GustaAzevedo/ml-conferencia).

## O problema

Conferir pacotes em uma lista impressa é lento, e o erro só aparece depois. Quem confere tem o leitor em uma mão e a caixa na outra.

| O que o galpão precisa | O que o sistema faz |
|---|---|
| Resposta sem ir até a tela | Uma palavra ocupa quase tudo. Amarelo segue, preto já foi lido, vermelho separa. Cada resposta tem um som |
| Ler mais rápido do que a rede responde | Os códigos esperam na fila e vão um de cada vez. O que falhar pode ser reenviado |
| Um resultado que ninguém muda depois | A conferência finalizada fecha de vez, com o que confere, o que falta e o que veio a mais |
| Pessoas e poderes diferentes | Operadores leem. Só gerentes importam listas, finalizam conferências e cuidam da equipe |

## Como rodar

O passo a passo para quem não programa está em [COMO-RODAR.md](COMO-RODAR.md). Em resumo:

1. **Instale o [Docker Desktop](https://www.docker.com/products/docker-desktop/)** e abra o programa.
2. **[Baixe o projeto](https://github.com/GustaAzevedo/MLConf-Back/archive/refs/heads/main.zip)** e extraia o ZIP, ou clone o repositório.
3. **Inicie.** No Windows, abra `start.bat`. No Mac ou Linux, rode `sh start.sh` na pasta do projeto.

O sistema abre em <http://localhost:8088>. Entre com o nome `manager`. A senha é o que vem depois de `MLCONF_MANAGER_PASSWORD=` no arquivo `.env`.

**Experimente:** baixe a planilha de exemplo em *Nova conferência*, comece, leia `1001`, `1002` e `1099` e finalize. O resultado tem dois conferidos, três faltando e um a mais.

## Segurança em resumo

- **Injeção de SQL:** todo valor vai como parâmetro, e os ataques são testados.
- **Rotas:** tudo é negado, menos o que está em uma lista com o papel de quem pode. O teste lê as rotas do sistema em execução e tenta cada uma sem login.
- **Senhas:** cinco erros fazem o visitante esperar 15 minutos naquela conta.
- **Robôs e excesso de pedidos:** limites no nginx e na API, e bloqueio de quem insiste.
- **Acesso removido:** quem sai da equipe perde o acesso na hora, mesmo com a sessão aberta.
- **Banco:** a API usa um usuário que só alcança os próprios dados.

A tabela completa, a arquitetura e as decisões técnicas estão no [README em inglês](README.md#how-it-is-built). Para colocar na internet, siga a [lista de produção](docs/production.md).

## Testes

```bash
mvn verify
```

Precisa de JDK 17, Maven 3.9+ e Docker.

## Limites desta versão

Precisa de conexão para funcionar. Não registra quem leu cada pacote, e uma leitura não pode ser desfeita.

## Licença

[MIT](LICENSE)
