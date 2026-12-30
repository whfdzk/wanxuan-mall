/**
 * 轮播图：自动播放 + 左右箭头 + 圆点指示，鼠标悬停时暂停。
 * 只依赖原生 DOM API，不引入任何第三方库。
 */
(function () {
  'use strict';

  var INTERVAL = 4000;
  var track = document.getElementById('carouselTrack');
  if (!track) {
    return;
  }

  var slides = Array.prototype.slice.call(track.querySelectorAll('.carousel-slide'));
  var dotsBox = document.getElementById('carouselDots');
  var prevBtn = document.getElementById('carouselPrev');
  var nextBtn = document.getElementById('carouselNext');
  var carousel = document.getElementById('carousel');
  var current = 0;
  var timer = null;

  // 按图片数量生成圆点
  slides.forEach(function (_, index) {
    var dot = document.createElement('button');
    dot.type = 'button';
    dot.className = 'carousel-dot' + (index === 0 ? ' is-active' : '');
    dot.setAttribute('aria-label', '切换到第 ' + (index + 1) + ' 张');
    dot.addEventListener('click', function () {
      go(index);
    });
    dotsBox.appendChild(dot);
  });
  var dots = Array.prototype.slice.call(dotsBox.children);

  function go(index) {
    // 取模实现首尾循环：-1 回到最后一张，length 回到第一张
    current = (index + slides.length) % slides.length;
    slides.forEach(function (slide, i) {
      slide.classList.toggle('is-active', i === current);
    });
    dots.forEach(function (dot, i) {
      dot.classList.toggle('is-active', i === current);
    });
  }

  function start() {
    stop();
    timer = window.setInterval(function () {
      go(current + 1);
    }, INTERVAL);
  }

  function stop() {
    if (timer !== null) {
      window.clearInterval(timer);
      timer = null;
    }
  }

  prevBtn.addEventListener('click', function () {
    go(current - 1);
  });

  nextBtn.addEventListener('click', function () {
    go(current + 1);
  });

  carousel.addEventListener('mouseenter', stop);
  carousel.addEventListener('mouseleave', start);

  go(0);
  start();
})();