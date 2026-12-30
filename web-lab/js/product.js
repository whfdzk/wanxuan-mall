/**
 * 商品列表：本地演示数据 + 检索校验 + 表格渲染 + 新增 / 编辑 / 删除 / 上下架。
 * 数据结构照着后端 /api/admin/products 的返回字段命名，后续可直接换成 fetch 请求。
 */
(function () {
  'use strict';

  // ---------- 演示数据 ----------
  var products = [
    { id: 29753, title: '木白 法式收腰连衣裙 雪纺', brand: '木白', category: '连衣裙', price: 189, stock: 230, status: 'ON' },
    { id: 29720, title: '小满记 绿色碎花吊带裙', brand: '小满记', category: '连衣裙', price: 129, stock: 86, status: 'ON' },
    { id: 29688, title: '云朵厂 宽松圆领卫衣 加绒', brand: '云朵厂', category: '卫衣', price: 159, stock: 0, status: 'OFF' },
    { id: 29654, title: '青岑 落肩连帽卫衣 秋季新款', brand: '青岑', category: '卫衣', price: 219, stock: 512, status: 'ON' },
    { id: 29601, title: '木白 陶瓷马克杯 350ml', brand: '木白', category: '马克杯', price: 39, stock: 8, status: 'ON' },
    { id: 29580, title: '小满记 粗陶马克杯 哑光釉', brand: '小满记', category: '马克杯', price: 59, stock: 342, status: 'ON' },
    { id: 29512, title: '云朵厂 短毛地毯 客厅款', brand: '云朵厂', category: '地毯', price: 269, stock: 45, status: 'ON' },
    { id: 29488, title: '青岑 波斯风印花地毯', brand: '青岑', category: '地毯', price: 399, stock: 17, status: 'OFF' }
  ];

  // ---------- 元素引用 ----------
  var filterForm = document.getElementById('filterForm');
  var keywordInput = document.getElementById('fKeyword');
  var brandSelect = document.getElementById('fBrand');
  var categorySelect = document.getElementById('fCategory');
  var minPriceInput = document.getElementById('fMinPrice');
  var maxPriceInput = document.getElementById('fMaxPrice');
  var body = document.getElementById('productBody');
  var emptyText = document.getElementById('emptyText');
  var summary = document.getElementById('tableSummary');
  var statBody = document.getElementById('statBody');

  var productModal = document.getElementById('productModal');
  var productForm = document.getElementById('productForm');
  var modalTitle = document.getElementById('productModalTitle');
  var fields = {
    id: document.getElementById('pId'),
    title: document.getElementById('pTitle'),
    brand: document.getElementById('pBrand'),
    category: document.getElementById('pCategory'),
    price: document.getElementById('pPrice'),
    stock: document.getElementById('pStock')
  };

  // ---------- 通用校验工具 ----------
  function setError(input, errorId, message) {
    var tip = document.getElementById(errorId);
    if (tip) {
      tip.textContent = message || '';
    }
    if (input) {
      input.classList.toggle('is-invalid', Boolean(message));
    }
  }

  /** 非空且是正数（最多两位小数） */
  function isPositiveMoney(text) {
    return /^\d+(\.\d{1,2})?$/.test(text) && Number(text) > 0;
  }

  /** 非负整数 */
  function isNonNegativeInt(text) {
    return /^\d+$/.test(text);
  }

  // ---------- 渲染 ----------
  function renderStats() {
    var map = {};
    products.forEach(function (item) {
      if (!map[item.category]) {
        map[item.category] = { count: 0, sales: 0, min: item.price };
      }
      var stat = map[item.category];
      stat.count += 1;
      stat.min = Math.min(stat.min, item.price);
    });
    var rows = Object.keys(map).map(function (name) {
      var stat = map[name];
      return '<tr><td>' + escapeHtml(name) + '</td>' +
        '<td class="align-right">' + stat.count + '</td>' +
        '<td class="align-right">' + stat.sales + '</td>' +
        '<td class="align-right">' + stat.min.toFixed(2) + '</td></tr>';
    });
    statBody.innerHTML = rows.join('');
  }

  function escapeHtml(text) {
    return String(text)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  }

  function render() {
    var rows = list.map(function (item) {
      var statusClass = item.status === 'ON' ? 'status-on' : 'status-off';
      var statusText = item.status === 'ON' ? '在售' : '已下架';
      var stockClass = item.stock < 10 ? 'stock-low' : '';
      return '<tr>' +
        '<td>' + item.id + '</td>' +
        '<td>' + escapeHtml(item.title) + '</td>' +
        '<td>' + escapeHtml(item.brand) + '</td>' +
        '<td>' + escapeHtml(item.category) + '</td>' +
        '<td class="align-right">' + item.price.toFixed(2) + '</td>' +
        '<td class="align-right ' + stockClass + '">' + item.stock + '</td>' +
        '<td><span class="status-tag ' + statusClass + '">' + statusText + '</span></td>' +
        '<td class="align-right">' +
          '<button type="button" class="btn-link" data-action="edit" data-id="' + item.id + '">编辑</button>' +
          '<button type="button" class="btn-link" data-action="toggle" data-id="' + item.id + '">' + (item.status === 'ON' ? '下架' : '上架') + '</button>' +
          '<button type="button" class="btn-link danger" data-action="delete" data-id="' + item.id + '">删除</button>' +
        '</td>' +
      '</tr>';
    });
    body.innerHTML = rows.join('');
    emptyText.hidden = list.length > 0;
    summary.textContent = '共 ' + products.length + ' 件商品，当前显示 ' + list.length + ' 件';
    renderStats();
  }

  // ---------- 检索 ----------
  var list = products.slice();

  function validateFilter() {
    var ok = true;
    var keyword = keywordInput.value.trim();
    if (keyword.length > 20) {
      setError(keywordInput, 'fKeywordErr', '关键词最多 20 个字');
      ok = false;
    } else {
      setError(keywordInput, 'fKeywordErr', '');
    }

    var minText = minPriceInput.value.trim();
    var maxText = maxPriceInput.value.trim();
    var minOk = true;
    var maxOk = true;

    if (minText && !isPositiveMoney(minText)) {
      setError(minPriceInput, 'fMinPriceErr', '最低价要填大于 0 的数字，最多两位小数');
      ok = false;
      minOk = false;
    } else {
      setError(minPriceInput, 'fMinPriceErr', '');
    }

    if (maxText && !isPositiveMoney(maxText)) {
      setError(maxPriceInput, 'fMaxPriceErr', '最高价要填大于 0 的数字，最多两位小数');
      ok = false;
      maxOk = false;
    } else {
      setError(maxPriceInput, 'fMaxPriceErr', '');
    }

    // 两个都合法才比较大小
    if (minOk && maxOk && minText && maxText && Number(minText) > Number(maxText)) {
      setError(maxPriceInput, 'fMaxPriceErr', '最高价不能低于最低价');
      ok = false;
    }
    return ok;
  }

  filterForm.addEventListener('submit', function (event) {
    event.preventDefault();
    if (!validateFilter()) {
      return;
    }
    var keyword = keywordInput.value.trim().toLowerCase();
    var brand = brandSelect.value;
    var category = categorySelect.value;
    var min = minPriceInput.value.trim() ? Number(minPriceInput.value) : null;
    var max = maxPriceInput.value.trim() ? Number(maxPriceInput.value) : null;

    list = products.filter(function (item) {
      var hitKeyword = !keyword || item.title.toLowerCase().indexOf(keyword) >= 0 || item.brand.toLowerCase().indexOf(keyword) >= 0;
      var hitBrand = !brand || item.brand === brand;
      var hitCategory = !category || item.category === category;
      var hitMin = min === null || item.price >= min;
      var hitMax = max === null || item.price <= max;
      return hitKeyword && hitBrand && hitCategory && hitMin && hitMax;
    });
    render();
  });

  filterForm.addEventListener('reset', function () {
    // reset 事件发生在清空之前，延迟到下一帧再恢复列表
    window.setTimeout(function () {
      setError(keywordInput, 'fKeywordErr', '');
      setError(minPriceInput, 'fMinPriceErr', '');
      setError(maxPriceInput, 'fMaxPriceErr', '');
      list = products.slice();
      render();
    }, 0);
  });

  // 输入时实时清掉旧的错误提示
  [keywordInput, minPriceInput, maxPriceInput].forEach(function (input) {
    input.addEventListener('input', function () {
      input.classList.remove('is-invalid');
    });
  });

  // ---------- 表格操作（事件委托） ----------
  body.addEventListener('click', function (event) {
    var button = event.target.closest('button[data-action]');
    if (!button) {
      return;
    }
    var id = Number(button.getAttribute('data-id'));
    var action = button.getAttribute('data-action');
    var item = products.find(function (p) { return p.id === id; });
    if (!item) {
      return;
    }

    if (action === 'toggle') {
      item.status = item.status === 'ON' ? 'OFF' : 'ON';
      render();
    } else if (action === 'delete') {
      if (window.confirm('确定删除「' + item.title + '」吗？')) {
        products = products.filter(function (p) { return p.id !== id; });
        list = list.filter(function (p) { return p.id !== id; });
        render();
      }
    } else if (action === 'edit') {
      openProductModal(item);
    }
  });

  // ---------- 新增 / 编辑弹层 ----------
  var editingId = null;

  function openProductModal(item) {
    editingId = item ? item.id : null;
    modalTitle.textContent = item ? '编辑商品' : '新增商品';
    fields.id.value = item ? item.id : '';
    fields.title.value = item ? item.title : '';
    fields.brand.value = item ? item.brand : '';
    fields.category.value = item ? item.category : '';
    fields.price.value = item ? item.price : '';
    fields.stock.value = item ? item.stock : '';
    clearProductErrors();
    productModal.hidden = false;
    fields.title.focus();
  }

  function clearProductErrors() {
    setError(fields.title, 'pTitleErr', '');
    setError(fields.brand, 'pBrandErr', '');
    setError(fields.category, 'pCategoryErr', '');
    setError(fields.price, 'pPriceErr', '');
    setError(fields.stock, 'pStockErr', '');
  }

  function validateProduct() {
    var ok = true;
    var title = fields.title.value.trim();
    var brand = fields.brand.value.trim();
    var category = fields.category.value;
    var price = fields.price.value.trim();
    var stock = fields.stock.value.trim();

    if (title.length < 2 || title.length > 40) {
      setError(fields.title, 'pTitleErr', '标题要有 2 到 40 个字');
      ok = false;
    } else {
      setError(fields.title, 'pTitleErr', '');
    }
    if (!brand) {
      setError(fields.brand, 'pBrandErr', '品牌不能为空');
      ok = false;
    } else {
      setError(fields.brand, 'pBrandErr', '');
    }
    if (!category) {
      setError(fields.category, 'pCategoryErr', '请选择类目');
      ok = false;
    } else {
      setError(fields.category, 'pCategoryErr', '');
    }
    if (!isPositiveMoney(price)) {
      setError(fields.price, 'pPriceErr', '价格要大于 0，最多两位小数');
      ok = false;
    } else {
      setError(fields.price, 'pPriceErr', '');
    }
    if (!isNonNegativeInt(stock)) {
      setError(fields.stock, 'pStockErr', '库存要填非负整数');
      ok = false;
    } else {
      setError(fields.stock, 'pStockErr', '');
    }
    return ok;
  }

  productForm.addEventListener('submit', function (event) {
    event.preventDefault();
    if (!validateProduct()) {
      return;
    }
    var data = {
      title: fields.title.value.trim(),
      brand: fields.brand.value.trim(),
      category: fields.category.value,
      price: Number(fields.price.value),
      stock: Number(fields.stock.value)
    };
    if (editingId === null) {
      var maxId = products.reduce(function (max, p) { return Math.max(max, p.id); }, 29000);
      products.unshift(Object.assign({ id: maxId + 1, status: 'ON' }, data));
    } else {
      var target = products.find(function (p) { return p.id === editingId; });
      Object.assign(target, data);
    }
    productModal.hidden = true;
    list = products.slice();
    render();
  });

  document.getElementById('addProductBtn').addEventListener('click', function () {
    openProductModal(null);
  });
  document.getElementById('cancelProductBtn').addEventListener('click', function () {
    productModal.hidden = true;
  });
  document.getElementById('closeProductBtn').addEventListener('click', function () {
    productModal.hidden = true;
  });

  // 弹层输入时实时清错
  Object.keys(fields).forEach(function (key) {
    var input = fields[key];
    if (input) {
      input.addEventListener('input', function () {
        input.classList.remove('is-invalid');
      });
    }
  });

  render();
})();