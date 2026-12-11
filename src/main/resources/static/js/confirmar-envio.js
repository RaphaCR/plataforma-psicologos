// Pede confirmação na tela antes de enviar qualquer formulário marcado com data-confirmar="mensagem".
// Opcional: data-confirmar-botao="Texto do botão" (padrão "Confirmar").
// Usa <dialog> com showModal(): o navegador já prende o foco dentro dele, fecha no Esc
// e desenha o fundo (::backdrop), que o CSS desfoca.
(() => {
    const dialogo = document.createElement('dialog');
    dialogo.className = 'confirmacao';
    dialogo.setAttribute('aria-labelledby', 'confirmacao-titulo');
    dialogo.innerHTML = `
        <h2 id="confirmacao-titulo">Tem certeza?</h2>
        <p class="confirmacao-mensagem"></p>
        <div class="acoes">
            <button class="botao secundario" type="button" data-acao="cancelar">Cancelar</button>
            <button class="botao perigo" type="button" data-acao="confirmar"></button>
        </div>`;
    document.body.appendChild(dialogo);

    const mensagemEl = dialogo.querySelector('.confirmacao-mensagem');
    const cancelar = dialogo.querySelector('[data-acao="cancelar"]');
    const confirmar = dialogo.querySelector('[data-acao="confirmar"]');
    let formPendente = null;

    // Escuta o documento inteiro (e não cada botão) porque a busca ao vivo troca a tabela
    // e os formulários novos também precisam da confirmação.
    document.addEventListener('submit', e => {
        const form = e.target;
        const mensagem = form.dataset && form.dataset.confirmar;
        if (!mensagem) return;

        e.preventDefault();
        formPendente = form;
        // textContent, e não innerHTML: o nome do paciente nunca vira HTML.
        mensagemEl.textContent = mensagem;
        confirmar.textContent = form.dataset.confirmarBotao || 'Confirmar';
        dialogo.showModal();
        cancelar.focus(); // foco no caminho seguro: Enter sem querer não apaga nada
    });

    confirmar.addEventListener('click', () => {
        const form = formPendente;
        dialogo.close();
        if (form) form.submit(); // submit() não dispara o evento de novo, então não reabre
    });

    cancelar.addEventListener('click', () => dialogo.close());

    // Clique no fundo desfocado também cancela.
    dialogo.addEventListener('click', e => { if (e.target === dialogo) dialogo.close(); });

    dialogo.addEventListener('close', () => { formPendente = null; });
})();
