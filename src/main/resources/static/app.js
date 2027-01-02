(() => {
    const $ = s => document.querySelector(s), $$ = s => [...document.querySelectorAll(s)];
    let auth = '', me = null;
    const BG = {A_POS:'A+',A_NEG:'A-',B_POS:'B+',B_NEG:'B-',AB_POS:'AB+',AB_NEG:'AB-',O_POS:'0+',O_NEG:'0-'};
    const TR = {ERYTHROCYTE:'Eritrosit',PLATELET:'Trombosit',PLASMA:'Plazma',PENDING:'Bekliyor',APPROVED:'Onaylandı',REJECTED:'Reddedildi',CANCELLED:'İptal',FULFILLED:'Karşılandı',ACTIVE:'Aktif',YOK:'Seviye yok',BASLANGIC:'Başlangıç',DUZENLI:'Düzenli',KAHRAMAN:'Kahraman'};
    const esc = v => String(v ?? '').replace(/[&<>"']/g, c => '&#' + c.charCodeAt(0) + ';');
    const t = v => esc(TR[v] || BG[v] || v);

    async function api(path, method = 'GET', body, raw) {
        const r = await fetch('/api/' + path, {method, headers: {Authorization: auth, 'X-Requested-With': 'XMLHttpRequest', ...(body && {'Content-Type': 'application/json'})}, body: body && JSON.stringify(body)});
        if (!r.ok) {
            const s = await r.text();
            throw Error(r.status === 401 ? 'E-posta veya şifre hatalı' : r.status === 403 ? 'Bu işlem için yetkin yok' : s && !s.startsWith('{') ? s : 'İstek reddedildi, alanları kontrol et');
        }
        if (raw) return r.blob();
        const s = await r.text();
        try { return JSON.parse(s); } catch { return s; }
    }
    const basic = (e, p) => 'Basic ' + btoa(String.fromCharCode(...new TextEncoder().encode(e + ':' + p)));

    const card = (title, body) => `<div class="card" style="margin-bottom:18px"><div class="card-title"><h3>${title}</h3></div>${body}</div>`;
    const table = (heads, rows) => rows.length ? `<div class="table-wrap"><table><thead><tr>${heads.map(h => `<th>${h}</th>`).join('')}</tr></thead><tbody>${rows.map(r => `<tr>${r.map(c => `<td>${c}</td>`).join('')}</tr>`).join('')}</tbody></table></div>` : '<div class="empty">Kayıt yok</div>';
    const btn = (label, path, method = 'PUT', cls = 'secondary', ask = '') => `<button type="button" class="btn ${cls} small" data-path="${path}" data-method="${method}" data-ask="${ask}">${label}</button> `;
    const inp = (name, label, type = 'text', value = '', extra = 'required') => `<div class="field"><label>${label}</label><input name="${name}" type="${type}" value="${esc(value)}" ${extra}></div>`;
    const sel = (name, label, opts, cur) => `<div class="field"><label>${label}</label><select name="${name}">${opts.map(([v, l]) => `<option value="${v}" ${v === cur ? 'selected' : ''}>${esc(l)}</option>`).join('')}</select></div>`;
    const chk = (name, label, on) => `<label class="checkline"><input type="checkbox" name="${name}" ${on ? 'checked' : ''}> ${label}</label>`;
    const form = (id, fields, label) => `<form data-form="${id}"><div class="field-grid">${fields}</div><div class="form-actions"><button class="btn primary">${label}</button></div></form>`;
    const bgs = Object.entries(BG), comps = ['ERYTHROCYTE','PLATELET','PLASMA'].map(c => [c, TR[c]]);
    const stat = (label, num) => `<div class="card stat"><div><div class="label">${label}</div><div class="num">${esc(num)}</div></div></div>`;

    const pages = {
        async dashboard() {
            if (me.role === 'DONOR') {
                const [lv, ds, bs, ns] = await Promise.all([api('donors/me/level'), api('donations'), api('brotherhood'), api('notifications')].map(p => p.catch(() => [])));
                return `<div class="grid stats">${stat('Seviye', TR[lv] || '-')}${stat('Onaylı bağış', ds.filter(d => d.status === 'APPROVED').length)}${stat('Kan kardeşi', bs.filter(b => b.status === 'ACTIVE').length + ' / 5')}${stat('Okunmamış bildirim', ns.filter(n => !n.read).length)}</div>`;
            }
            const [st, rq] = await Promise.all([api('hospital/stock'), api('hospital/requests')]);
            return `<div class="grid stats">${stat('Stoktaki ünite', st.reduce((a, s) => a + s.units, 0))}${stat('Açık talep', rq.filter(r => r.status === 'PENDING').length)}</div>`;
        },
        async profile() {
            const p = await api('donors/me').catch(() => ({}));
            return card('Bilgilerim', form('profile', inp('fullName','Ad Soyad','text',p.fullName) + inp('phone','Telefon','tel',p.phone,'') + inp('birthDate','Doğum tarihi','date',p.birthDate) + sel('bloodGroup','Kan grubu',bgs,p.bloodGroup) + inp('weightKg','Kilo','number',p.weightKg) + inp('city','Şehir','text',p.city) + chk('brotherhoodConsent','Kan kardeşliğine katılıyorum',p.brotherhoodConsent), 'Kaydet'));
        },
        async donations() {
            const [hs, ds] = await Promise.all([api('hospitals'), api('donations').catch(() => [])]);
            const name = id => esc(hs.find(h => h.id === id)?.name);
            return card('Randevu al', form('appointment', sel('hospitalId','Hastane',hs.map(h => [h.id, h.name])) + sel('component','Bileşen',comps) + inp('appointmentAt','Tarih ve saat','datetime-local') + '<label class="checkline"><input type="checkbox" name="healthConfirmed" required> Sağlık bilgilerim güncel.</label>', 'Randevu Al'))
                + card('Bağış geçmişim', table(['Tarih','Hastane','Bileşen','Durum',''], ds.map(d => [esc(d.appointmentAt.replace('T',' ')), name(d.hospitalId), t(d.component), t(d.status) + (d.rejectReason ? ': ' + esc(d.rejectReason) : ''), d.status === 'PENDING' ? btn('İptal', `donations/${d.id}/cancel`, 'PUT', 'danger', 'confirm') : ''])));
        },
        async siblings() {
            const list = await api('brotherhood');
            return card('Kan kardeşlerim', btn('Eşleşme ara', 'brotherhood/match', 'POST', 'primary') + btn('Kardeşlerime acil bildirim', 'brotherhood/alert', 'POST', 'danger', 'confirm') + table(['Ad','Şehir','Kan grubu','Durum',''], list.map(b => [esc(b.fullName), esc(b.city), t(b.bloodGroup), t(b.status), b.status === 'ACTIVE' ? btn('Sonlandır', `brotherhood/${b.matchId}/end`, 'PUT', 'danger', 'confirm') : b.approvedByMe ? 'Karşı onay bekleniyor' : btn('Kabul', `brotherhood/${b.matchId}/accept`, 'PUT', 'success') + btn('Reddet', `brotherhood/${b.matchId}/reject`, 'PUT', 'danger')])));
        },
        async emergency() {
            if (me.role === 'DONOR') {
                const list = await api('emergencies');
                return card('Sana uygun acil ihtiyaçlar', table(['Hastane','Kan','Bileşen','Ünite','Yanıt'], list.map(e => [esc(e.name), t(e.bg), t(e.component), e.units, btn('Gelebilirim', `emergencies/${e.id}/respond?canCome=true`, 'POST', 'success') + btn('Gelemiyorum', `emergencies/${e.id}/respond?canCome=false`, 'POST')])));
            }
            const list = await api('hospital/requests');
            return card('Yeni talep', form('request', sel('bloodGroup','Kan grubu',bgs) + sel('component','Bileşen',comps) + inp('units','Ünite','number',1,'required min="1"') + inp('description','Açıklama','text','','') + chk('emergency','Acil'), 'Talep Oluştur'))
                + card('Talepler', table(['No','Kan','Bileşen','Ünite','Durum',''], list.map(r => [r.id, t(r.bloodGroup), t(r.component), r.units, t(r.status), (r.status === 'PENDING' ? btn('Stoktan karşıla', `hospital/requests/${r.id}/fulfill`, 'PUT', 'success') + btn('İptal', `hospital/requests/${r.id}/cancel`, 'PUT', 'danger', 'confirm') : '') + `<button type="button" class="btn secondary small" data-responses="${r.id}">Yanıtlar</button>`])));
        },
        async stock() {
            const list = await api('hospital/stock');
            return card('Kan stokları', table(['Kan','Bileşen','Ünite','Son kullanma',''], list.map(s => [t(s.bloodGroup), t(s.component), s.units, esc(s.expiresOn), s.units > 0 ? btn('Stok çıkışı', `hospital/stock/${s.id}/remove`, 'POST', 'danger', 'stockout') : ''])));
        },
        async 'hospital-donations'() {
            const list = await api('hospital/donations');
            return card('Bağış kayıtları', table(['Bağışçı','Kan','Bileşen','Tarih','Durum',''], list.map(d => [esc(d.name), t(d.bg), t(d.component), esc(d.at), t(d.status), d.status === 'PENDING' ? btn('Onayla', `hospital/donations/${d.id}/approve`, 'PUT', 'success', 'group') + btn('Reddet', `hospital/donations/${d.id}/reject`, 'PUT', 'danger', 'reason') : ''])));
        },
        async transfers() {
            const [hs, list] = await Promise.all([api('hospitals'), api('hospital/transfers')]);
            const name = id => esc(hs.find(h => h.id === id)?.name);
            return card('Transfer iste', form('transfer', sel('fromHospitalId','Kaynak hastane',hs.filter(h => h.name !== me.name).map(h => [h.id, h.name])) + sel('bloodGroup','Kan grubu',bgs) + sel('component','Bileşen',comps) + inp('units','Ünite','number',1,'required min="1"'), 'Gönder'))
                + card('Transferler', table(['Kaynak','Hedef','Kan','Ünite','Durum',''], list.map(x => [name(x.fromHospitalId), name(x.toHospitalId), t(x.bloodGroup), x.units, t(x.status), x.status === 'PENDING' && name(x.fromHospitalId) === esc(me.name) ? btn('Onayla', `hospital/transfers/${x.id}/approve`, 'PUT', 'success') + btn('Reddet', `hospital/transfers/${x.id}/reject`, 'PUT', 'danger') : ''])));
        },
        async campaigns() {
            const list = await api('campaigns');
            return (me.role === 'HOSPITAL' ? card('Yeni kampanya', form('campaign', inp('title','Ad') + inp('eventDate','Tarih','date') + inp('capacity','Kontenjan','number',30), 'Oluştur')) : '')
                + card('Kampanyalar', table(['Ad','Tarih','Kontenjan',''], list.map(c => [esc(c.title), esc(c.eventDate), c.capacity, me.role === 'DONOR' ? btn('Katıl', `campaigns/${c.id}/participation`, 'POST', 'success') + btn('Ayrıl', `campaigns/${c.id}/participation`, 'DELETE') : ''])));
        },
        async rewards() {
            const lv = await api('donors/me/level');
            return card('Bağışçı seviyen', `<div class="reward-num">${t(lv)}</div>` + table(['Onaylı bağış','Seviye'], [['1–4','Başlangıç'],['5–9','Düzenli'],['10+','Kahraman']]));
        },
        async notifications() {
            const list = await api('notifications');
            return card('Bildirimler', table(['Mesaj',''], list.reverse().map(n => [esc(n.message), n.read ? 'Okundu' : btn('Okundu işaretle', `notifications/${n.id}/read`)])));
        },
        async reports() {
            return card('Rapor', form('report', inp('from','Başlangıç','date') + inp('to','Bitiş','date') + chk('csv','CSV olarak indir'), 'Getir') + '<div id="reportOut"></div>');
        },
        async staff() {
            const list = await api('hospital/staff');
            const yn = v => v ? '✓' : '✗';
            return card('Personel ekle', form('staff', inp('email','E-posta','email') + inp('password','Şifre','password','','required minlength="9"') + chk('canVerify','Bağış doğrulama') + chk('canManageStock','Stok') + chk('canTransfer','Transfer'), 'Ekle'))
                + card('Personel', table(['No','Doğrulama','Stok','Transfer'], list.map(s => [s.id, yn(s.canVerify), yn(s.canManageStock), yn(s.canTransfer)])));
        }
    };

    async function load(page) {
        if (!me || !pages[page]) return;
        const sec = $('#page-' + page), head = sec.querySelector('.page-head');
        let body = sec.querySelector('.live');
        if (!body) { [...sec.children].forEach(c => c !== head && c.remove()); body = document.createElement('div'); body.className = 'live'; sec.append(body); }
        head.querySelectorAll('button, .tag').forEach(e => e.id === 'mainAction' ? e.classList.add('hidden') : e.remove());
        try { body.innerHTML = await pages[page](); } catch (e) { body.innerHTML = `<div class="empty">${esc(e.message)}</div>`; }
    }

// E2E test alanı kaldırılır, yeni menüler eklenir
    $('[data-page="e2e-tests"]').remove(); $('#page-e2e-tests').remove();
    $('[data-page="rewards"]').dataset.for = 'donor';
    for (const [id, title, roles] of [['campaigns','Kampanyalar','donor hospital staff'], ['reports','Raporlar','hospital staff'], ['staff','Personel','hospital']]) {
        pageNames[id] = title;
        $('.content').insertAdjacentHTML('beforeend', `<section class="section" id="page-${id}"><div class="page-head"><h1>${title}</h1></div></section>`);
        $('#nav').insertAdjacentHTML('beforeend', `<button data-page="${id}" data-for="${roles}"><span class="ico">•</span><span class="navtext">${title}</span></button>`);
        $(`#nav [data-page="${id}"]`).onclick = () => navigate(id);
    }
    const baseNav = navigate, baseEnter = enterApp, baseLogout = logout;
    navigate = p => { baseNav(p); load(p); };
    $('.topbar .btn').onclick = () => navigate('notifications');

    async function signIn(email, password) {
        auth = basic(email, password);
        me = await api('me');
        baseEnter(me.role.toLowerCase());
        $('#welcome').textContent = 'Merhaba, ' + me.name;
        $('#topAvatar').textContent = me.name.slice(0, 2).toUpperCase();
    }
    logout = () => { auth = ''; me = null; $$('.live').forEach(e => e.innerHTML = ''); baseLogout(); };

// Eski demo formlarının dinleyicilerini kaldır
    const fresh = id => { const f = $(id), c = f.cloneNode(true); f.replaceWith(c); return c; };
    fresh('#loginForm').addEventListener('submit', async e => {
        e.preventDefault();
        try { await signIn($('#loginEmail').value.trim(), $('#loginPassword').value); } catch (x) { toast(x.message); }
    });
    $('.login-panel > p.hint').remove();
    $('#regRole').closest('.field').remove(); $('#regHospital').remove(); $('#regStaff').remove();
    const reg = fresh('#registerForm');
    for (const n of ['tc','height','district','conditions','medications','allergies']) reg.querySelector(`[name="${n}"]`).closest('.field').remove();
    reg.parentElement.querySelector(':scope > p.hint')?.remove();
    reg.addEventListener('submit', async e => {
        e.preventDefault();
        const f = Object.fromEntries(new FormData(reg));
        try {
            auth = '';
            await api('users/register', 'POST', {email: f.email, password: f.password, role: 'DONOR'});
            auth = basic(f.email, f.password);
            await api('donors/me', 'PUT', {fullName: f.firstName + ' ' + f.lastName, phone: f.phone, birthDate: f.birthDate, bloodGroup: bgs.find(b => b[1] === f.blood)[0], weightKg: +f.weight, city: f.city, brotherhoodConsent: 'matchConsent' in f});
            await signIn(f.email, f.password); hideRegister(); reg.reset();
        } catch (x) { toast(x.message); }
    });

    $('.content').addEventListener('click', async e => {
        const b = e.target.closest('[data-path], [data-responses]');
        if (!b) return;
        try {
            if (b.dataset.responses) {
                const list = await api(`hospital/requests/${b.dataset.responses}/responses`);
                return alert(list.map(r => `${r.fullName}: ${r.canCome ? 'gelebilir ' + (r.phone || '') : 'gelemiyor'}`).join('\n') || 'Yanıt yok');
            }
            let {path, method, ask} = b.dataset;
            if (ask === 'confirm' && !confirm('Emin misin?')) return;
            if (ask === 'reason') { const r = prompt('Ret gerekçesi:'); if (!r) return; path += '?reason=' + encodeURIComponent(r); }
            if (ask === 'group') { const g = prompt('Hastanede test edilen kan grubu (A+, 0- gibi):'); const k = bgs.find(x => x[1] === g?.trim().toUpperCase()); if (!k) return toast('Geçerli bir kan grubu gir'); path += '?bloodGroup=' + k[0]; }
            if (ask === 'stockout') { const u = prompt('Kaç ünite çıkılacak?'); if (u === null) return; if (!/^[1-9]\d*$/.test(u.trim())) return toast('Geçerli bir miktar gir'); const r = prompt('Çıkış gerekçesi:'); if (!r || !r.trim()) return toast('Gerekçe zorunlu'); path += `?units=${u.trim()}&reason=${encodeURIComponent(r.trim())}`; }
            const res = await api(path, method);
            toast(typeof res === 'string' && res.length > 8 ? res : 'İşlem tamam');
            load(currentPage);
        } catch (x) { toast(x.message); }
    });

    $('.content').addEventListener('submit', async e => {
        const id = e.target.dataset.form;
        if (!id) return;
        e.preventDefault();
        const el = e.target, f = Object.fromEntries(new FormData(el));
        el.querySelectorAll('[type=checkbox]').forEach(c => f[c.name] = c.checked);
        try {
            if (id === 'report') {
                const q = `?from=${f.from}&to=${f.to}`;
                if (f.csv) {
                    const a = document.createElement('a'); a.href = URL.createObjectURL(await api('hospital/reports/csv' + q, 'GET', null, true)); a.download = 'rapor.csv'; a.click();
                } else {
                    const rows = await api('hospital/reports' + q);
                    $('#reportOut').innerHTML = table(['Kategori','Ayrıntı','Değer'], rows.map(r => [esc(r.category), t(r.detail), r.value]));
                }
                return;
            }
            if (id === 'profile') await api('donors/me', 'PUT', f);
            if (id === 'appointment') await api('donations', 'POST', f);
            if (id === 'request') await api('hospital/requests', 'POST', f);
            if (id === 'transfer') await api('hospital/transfers?' + new URLSearchParams(f), 'POST');
            if (id === 'campaign') await api('hospital/campaigns', 'POST', f);
            if (id === 'staff') await api('hospital/staff', 'POST', f);
            toast('Kaydedildi');
            load(currentPage);
        } catch (x) { toast(x.message); }
    });
})();