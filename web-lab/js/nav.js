/**
 * 导航联动：
 * 1. 一级水平导航点击后展开二级菜单（悬停展开由 CSS 负责），同时切换下方二级导航；
 * 2. 二级水平导航与下拉列表导航都能切换面板（商品列表 / 类目管理 / 类目统计 / 使用说明）。
 */
(function () {
  'use strict';

  var subLinks = Array.prototype.slice.call(document.querySelectorAll('.sub-link'));
  var panels = Array.prototype.slice.call(document.querySelectorAll('.panel[data-panel]'));
  var quickNav = document.getElementById('quickNav');
  var navLinks = Array.prototype.slice.call(document.querySelectorAll('.nav-link[data-level="1"]'));

  /** 显示指定面板，其余隐藏 */
  function showPanel(name) {
    var matched = false;
    panels.forEach(function (panel) {
      var active = panel.getAttribute('data-panel') === name;
      panel.hidden = !active;
      if (active) {
        matched = true;
      }
    });
    if (!matched) {
      return;
    }
    subLinks.forEach(function (link) {
      link.classList.toggle('active', link.getAttribute('data-panel') === name);
    });
    if (quickNav && quickNav.value !== name) {
      quickNav.value = name;
    }
  }

  subLinks.forEach(function (link) {
    link.addEventListener('click', function () {
      showPanel(link.getAttribute('data-panel'));
    });
  });

  // 下拉列表导航：change 时切换面板
  if (quickNav) {
    quickNav.addEventListener('change', function () {
      if (quickNav.value) {
        showPanel(quickNav.value);
      }
    });
  }

  // 一级导航：选中态 + 对应二级面板
  navLinks.forEach(function (link) {
    link.addEventListener('click', function () {
      var href = link.getAttribute('href') || '';
      var target = href.replace('#', '');
      if (['products', 'categories', 'stats', 'help'].indexOf(target) >= 0) {
        showPanel(target);
      }
    });
  });

  // 二级菜单里的链接：跳到对应面板（商品管理下的「库存概况」仍落在商品列表）
  var submenuLinks = Array.prototype.slice.call(document.querySelectorAll('.submenu a[data-sub]'));
  submenuLinks.forEach(function (link) {
    link.addEventListener('click', function () {
      var sub = link.getAttribute('data-sub');
      showPanel('category' === sub ? 'categories' : 'stats' === sub ? 'stats' : 'products');
    });
  });
})();