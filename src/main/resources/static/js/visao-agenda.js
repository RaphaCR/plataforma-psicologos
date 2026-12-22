// Troca de visão (Dia, Semana, Mês) assim que a opção é escolhida, sem precisar de botão.
document.querySelector('[data-visao]').addEventListener('change', e => e.target.form.submit());
