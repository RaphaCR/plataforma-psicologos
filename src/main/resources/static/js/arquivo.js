// Campo de arquivo: mostra o nome escolhido e avisa se passar do limite.
// O aviso é só conforto: quem barra é o servidor.
(() => {
    const LIMITE_BYTES = 10 * 1024 * 1024;
    const SEM_ARQUIVO = 'Nenhum arquivo selecionado';

    // Escuta o documento inteiro porque a busca ao vivo troca os formulários.
    document.addEventListener('change', e => {
        const campo = e.target;
        if (campo.type !== 'file') return;

        const arquivo = campo.files[0];
        const nome = campo.parentElement.querySelector('.arquivo-nome');
        // textContent, e não innerHTML: o nome do arquivo nunca vira HTML.
        if (nome) nome.textContent = arquivo ? arquivo.name : SEM_ARQUIVO;

        const grande = arquivo && arquivo.size > LIMITE_BYTES;
        campo.setCustomValidity(grande ? 'O arquivo passa do limite de 10 MB.' : '');
        campo.reportValidity();
    });
})();
