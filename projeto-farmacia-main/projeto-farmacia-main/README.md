# Sistema de Farmácia

Aplicativo de mesa em Java (Swing) para controle de uma farmácia: produtos, estoque, clientes e vendas. Não usa banco de dados nem bibliotecas externas.

## Como executar

### Windows

1. Baixe o projeto (no GitHub: **Code > Download ZIP**) e extraia o ZIP **inteiro**.
2. Abra a pasta `dist`.
3. Dê dois cliques em `Farmacia.exe`.

O repositório traz o `Farmacia.exe` e o `Farmacia.jar`, que precisam do **Java 17 ou superior** instalado. Os dois arquivos devem ficar na mesma pasta.

Para uma versão que roda **sem instalar Java**, gere a pasta `dist/runtime` conforme a seção [Como compilar](#como-compilar) e copie a pasta `dist` completa para o outro computador.

Como o executável não tem assinatura digital, o Windows pode exibir o aviso "O Windows protegeu o computador". Nesse caso, clique em **Mais informações** e em **Executar assim mesmo**.

### Pelo JAR (Windows, Linux ou macOS)

Requer Java 17 ou superior.

```
java -jar dist/Farmacia.jar
```

## Funcionalidades

| Aba | O que faz |
|---|---|
| **Vendas** | Monta o carrinho, escolhe o cliente, informa a receita, finaliza e mostra o comprovante |
| **Produtos** | Cadastra, edita, exclui, busca e registra entrada de estoque |
| **Clientes** | Cadastra, edita e exclui clientes |
| **Relatórios** | Total vendido, alertas de estoque e validade, histórico de vendas |

Na aba Produtos, a linha fica **vermelha** quando o produto está vencido e **amarela** quando o estoque está no mínimo ou abaixo dele.

No primeiro uso, o sistema cria seis produtos de exemplo (fictícios).

## Regras de negócio

- Produto vencido não pode ser vendido. No próprio dia da validade ele ainda pode.
- Não é possível vender mais do que há em estoque.
- Medicamento de **tarja vermelha** exige o número da receita.
- Medicamento de **tarja preta** exige o número da receita e um cliente cadastrado.
- Clientes com **60 anos ou mais** recebem **10% de desconto**.
- O CPF é validado pelos dígitos verificadores e não pode se repetir.
- Medicamentos precisam de data de validade; nos demais produtos ela é opcional.
- Alertas de validade consideram os próximos 30 dias.
- Excluir um produto ou cliente não altera o histórico de vendas.

As regras de tarja são uma simplificação para fins de estudo e não substituem a legislação sanitária.

## Roteiro rápido para testar

1. Em **Clientes**, cadastre uma pessoa. Para um teste, use o CPF `529.982.247-25`.
2. Em **Vendas**, adicione "Amoxicilina 500 mg" e clique em **Finalizar venda**: o sistema pede a receita.
3. Informe um número de receita e finalize: o comprovante aparece e o estoque diminui.
4. Em **Relatórios**, confira o total vendido e abra o comprovante pelo histórico.

## Onde os dados ficam

Tudo é salvo automaticamente em um arquivo local:

- Windows: `C:\Users\SEU_USUARIO\.farmacia-sistema\farmacia.dat`
- Linux e macOS: `~/.farmacia-sistema/farmacia.dat`

Para começar do zero, feche o programa e apague esse arquivo. Para fazer backup, copie-o.

É possível usar outro arquivo:

```
java -Dfarmacia.dados=caminho/meus-dados.dat -jar dist/Farmacia.jar
```

## Estrutura do projeto

```
projeto-farmacia/
├── src/farmacia/
│   ├── Main.java          ponto de entrada
│   ├── modelo/            Produto, Medicamento, ProdutoGeral, Cliente, Venda...
│   ├── servico/           regras de negócio (FarmaciaService)
│   ├── repositorio/       gravação e leitura do arquivo de dados
│   └── ui/                telas Swing
├── test/farmacia/         testes das regras de negócio
├── launcher/Farmacia.cs   código do Farmacia.exe
├── build.ps1              compila, testa e empacota
└── dist/                  programa pronto: Farmacia.exe e Farmacia.jar
```

### Conceitos de orientação a objetos aplicados

- **Herança:** `Medicamento` e `ProdutoGeral` estendem a classe abstrata `Produto`.
- **Polimorfismo:** `getTipo()`, `getDetalhes()`, `exigeReceita()` e `exigeCliente()` mudam conforme o produto.
- **Interface:** `Repositorio` separa as regras da forma de gravar os dados.
- **Encapsulamento:** as telas alteram os dados somente por meio do `FarmaciaService`.
- **Exceções próprias:** `RegraNegocioException` e `RepositorioException`.

## Como compilar

Requer JDK 17 ou superior. O script procura o JDK em `JAVA_HOME`, no `PATH` e no Android Studio.

No Windows, dentro da pasta do projeto:

```powershell
powershell -ExecutionPolicy Bypass -File .\build.ps1 -Executavel
```

O comando compila, roda os testes e gera a pasta `dist`. Sem `-Executavel`, gera apenas o JAR. O `.exe` usa o compilador C# que acompanha o .NET Framework do Windows.

Em Linux ou macOS:

```bash
mkdir -p dist
javac --release 17 -encoding UTF-8 -d build/classes $(find src -name "*.java")
jar --create --file dist/Farmacia.jar --main-class farmacia.Main -C build/classes .
```

## Limitações

- Uso por uma pessoa de cada vez: não abra duas janelas do programa sobre o mesmo arquivo de dados.
- Não há login nem níveis de acesso.
- O comprovante não tem valor fiscal.
- Os dados usam a serialização do Java; mudanças nas classes de modelo podem exigir migração do arquivo.

A pasta `dist/runtime`, quando gerada, contém arquivos do JDK usado na compilação (OpenJDK). As licenças estão em `dist/runtime/legal`.
