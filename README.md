# Dita 1.3

Teclado Android 8+ escrito em Java. Abra a pasta Dita no Android Studio com SDK 35, JDK 17 e Gradle 8.9. Execute a configuração app. O Android Studio usa sua própria chave de depuração. Para trocar do APK distribuído para uma versão assinada com outra chave, desinstale a versão anterior.

## Teste manual

Abra Dita, permita o microfone, habilite o teclado e selecione Dita. No campo de teste, pressione Enter e confirme que o cursor passa para a linha seguinte. Depois, escreva palavras usando áê para acentos e ?123 para números. Segure a seta para fixar maiúsculas. Toque em Ditar, fale e aguarde a inserção. Confira se Cancelar descarta a fala e se o botão de ditado desaparece em um campo de senha identificado pelo Android.

O aplicativo não guarda histórico. O serviço de voz do sistema pode usar a internet. Sem serviço compatível, a digitação manual permanece disponível.

## 1.2
Segure uma vogal, C ou N e escolha o acento na faixa superior. Arraste o espaço para mover o cursor. Dois espaços rápidos após letra ou número inserem ponto e espaço em texto comum. A vibração segue o sistema.

Para executar os testes locais com JDK 17 ou superior, rode `sh tests/run.sh` na raiz.

## 1.3
Sugestões locais por prefixo e correção de erros frequentes ao tocar em espaço. A lista inicial é pequena. Adicione palavras no Dita e toque em Salvar. O teclado não aprende automaticamente. Desative cada função separadamente.
