/**
 * 登录弹层：手机号、密码、算术验证码三项校验，错误提示动态显示。
 * 校验规则与后端 /api/auth/login 的约束保持一致，演示账号 13800000001 / 123456。
 */
(function () {
  'use strict';

  var modal = document.getElementById('loginModal');
  var openBtn = document.getElementById('openLoginBtn');
  var closeBtn = document.getElementById('closeLoginBtn');
  var form = document.getElementById('loginForm');
  var phoneInput = document.getElementById('loginPhone');
  var passwordInput = document.getElementById('loginPassword');
  var captchaInput = document.getElementById('loginCaptcha');
  var captchaBox = document.getElementById('captchaBox');
  var formError = document.getElementById('loginFormErr');
  var userChip = document.getElementById('userChip');
  var DEMO_ACCOUNT = { phone: '13800000001', password: '123456', nickname: '小鹿' };

  var captchaAnswer = 0;

  function setError(input, errorId, message) {
    var tip = document.getElementById(errorId);
    if (tip) {
      tip.textContent = message || '';
    }
    if (input) {
      input.classList.toggle('is-invalid', Boolean(message));
    }
  }

  /** 换一道新的加法题 */
  function refreshCaptcha() {
    var a = Math.floor(Math.random() * 9) + 1;
    var b = Math.floor(Math.random() * 9) + 1;
    captchaAnswer = a + b;
    captchaBox.textContent = a + ' + ' + b + ' = ?';
    captchaInput.value = '';
  }

  function validatePhone() {
    var value = phoneInput.value.trim();
    if (!value) {
      setError(phoneInput, 'loginPhoneErr', '请输入手机号');
      return false;
    }
    if (!/^1[3-9]\d{9}$/.test(value)) {
      setError(phoneInput, 'loginPhoneErr', '手机号格式不对，应为 1 开头的 11 位数字');
      return false;
    }
    setError(phoneInput, 'loginPhoneErr', '');
    return true;
  }

  function validatePassword() {
    var value = passwordInput.value;
    if (!value) {
      setError(passwordInput, 'loginPasswordErr', '请输入密码');
      return false;
    }
    if (value.length < 6 || value.length > 16) {
      setError(passwordInput, 'loginPasswordErr', '密码长度要在 6 到 16 位之间');
      return false;
    }
    setError(passwordInput, 'loginPasswordErr', '');
    return true;
  }

  function validateCaptcha() {
    var value = captchaInput.value.trim();
    if (!value) {
      setError(captchaInput, 'loginCaptchaErr', '请输入验证码');
      return false;
    }
    if (!/^\d+$/.test(value)) {
      setError(captchaInput, 'loginCaptchaErr', '验证码填数字');
      return false;
    }
    if (Number(value) !== captchaAnswer) {
      setError(captchaInput, 'loginCaptchaErr', '验证码不对，点右边换一题');
      return false;
    }
    setError(captchaInput, 'loginCaptchaErr', '');
    return true;
  }

  function showFormError(message) {
    formError.textContent = message;
    formError.hidden = !message;
  }

  // 失焦时校验单个字段，输入时先清掉旧提示
  phoneInput.addEventListener('blur', validatePhone);
  passwordInput.addEventListener('blur', validatePassword);
  captchaInput.addEventListener('blur', validateCaptcha);
  [phoneInput, passwordInput, captchaInput].forEach(function (input) {
    input.addEventListener('input', function () {
      input.classList.remove('is-invalid');
      showFormError('');
    });
  });

  captchaBox.addEventListener('click', function () {
    refreshCaptcha();
    setError(captchaInput, 'loginCaptchaErr', '');
  });

  form.addEventListener('submit', function (event) {
    event.preventDefault();
    // 三个字段都校验，不要用 && 短路，否则只显示第一个错
    var phoneOk = validatePhone();
    var passwordOk = validatePassword();
    var captchaOk = validateCaptcha();
    if (!phoneOk || !passwordOk || !captchaOk) {
      showFormError('请先把上面标红的输入项改正确');
      return;
    }
    // 演示用：这里核对固定账号，真实项目换成 POST /api/auth/login
    if (phoneInput.value.trim() !== DEMO_ACCOUNT.phone || passwordInput.value !== DEMO_ACCOUNT.password) {
      showFormError('手机号或密码不正确，演示账号 13800000001 / 123456');
      refreshCaptcha();
      return;
    }
    showFormError('');
    userChip.textContent = '你好，' + DEMO_ACCOUNT.nickname;
    openBtn.textContent = '退出';
    openBtn.setAttribute('data-state', 'logged-in');
    modal.hidden = true;
    form.reset();
  });

  openBtn.addEventListener('click', function () {
    if (openBtn.getAttribute('data-state') === 'logged-in') {
      // 已登录时再点一次就是退出
      userChip.textContent = '未登录';
      openBtn.textContent = '登录';
      openBtn.removeAttribute('data-state');
      return;
    }
    refreshCaptcha();
    [phoneInput, passwordInput, captchaInput].forEach(function (input) {
      input.classList.remove('is-invalid');
    });
    ['loginPhoneErr', 'loginPasswordErr', 'loginCaptchaErr'].forEach(function (id) {
      document.getElementById(id).textContent = '';
    });
    showFormError('');
    modal.hidden = false;
    phoneInput.focus();
  });

  closeBtn.addEventListener('click', function () {
    modal.hidden = true;
  });

  // 点击遮罩关闭
  modal.addEventListener('click', function (event) {
    if (event.target === modal) {
      modal.hidden = true;
    }
  });

  // Esc 关闭
  document.addEventListener('keydown', function (event) {
    if (event.key === 'Escape' && !modal.hidden) {
      modal.hidden = true;
    }
  });
})();