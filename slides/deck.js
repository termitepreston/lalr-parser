/*
 * Group 9 LALR(1) slide deck — navigation and interactive demos.
 *
 * This is presentation logic only.  The demos replay the precomputed arrays in
 * data.js; no parser is implemented here and nothing is fetched at runtime.
 */
(function () {
  "use strict";

  var DATA = window.LALR_DECK_DATA || {};
  var app = document.getElementById("deckApp");
  var deck = document.getElementById("deck");
  var slides = Array.prototype.slice.call(document.querySelectorAll(".slide"));
  if (!app || !deck || !slides.length) return;

  var currentIndex = 0;
  var currentStep = 0;
  var traceDemoControl = null;

  /* ------------------------------------------------------------------------
     Scaling the fixed 1600×900 stage
     ------------------------------------------------------------------------ */
  function fitDeck() {
    var scale = Math.min(window.innerWidth / 1600, window.innerHeight / 900);
    document.documentElement.style.setProperty("--deck-scale", String(scale));
  }
  fitDeck();
  window.addEventListener("resize", fitDeck);

  /* ------------------------------------------------------------------------
     Reveal engine
     ------------------------------------------------------------------------ */
  function maxStep(slide) {
    var steps = slide.querySelectorAll("[data-reveal]");
    var max = 0;
    Array.prototype.forEach.call(steps, function (el) {
      var n = Number(el.getAttribute("data-reveal")) || 0;
      if (n > max) max = n;
    });
    return max;
  }

  function applyReveals(slide, step) {
    Array.prototype.forEach.call(slide.querySelectorAll("[data-reveal]"), function (el) {
      var need = Number(el.getAttribute("data-reveal")) || 0;
      el.classList.toggle("is-on", need <= step);
    });
  }

  function slideTitle(slide) {
    return slide.getAttribute("data-title") || slide.querySelector("h2") && slide.querySelector("h2").textContent || "Slide";
  }

  function formatDuration(seconds) {
    var s = Math.max(0, Number(seconds) || 0);
    var m = Math.floor(s / 60);
    var rest = String(s % 60);
    if (rest.length < 2) rest = "0" + rest;
    return m + ":" + rest;
  }

  /* ------------------------------------------------------------------------
     Chrome
     ------------------------------------------------------------------------ */
  var slideNoEl = document.getElementById("slideNo");
  var slideTotalEl = document.getElementById("slideTotal");
  var slideTitleEl = document.getElementById("slideTitle");
  var progressFill = document.getElementById("progressFill");
  var progressDots = document.getElementById("progressDots");
  var overviewGrid = document.getElementById("overviewGrid");
  var overviewMeta = document.getElementById("overviewMeta");
  var dots = [];

  if (slideTotalEl) slideTotalEl.textContent = String(slides.length).padStart(2, "0");

  function buildDots() {
    if (!progressDots) return;
    slides.forEach(function (slide, i) {
      var b = document.createElement("button");
      b.type = "button";
      b.className = "progress-dot";
      b.setAttribute("data-goto", String(i));
      b.setAttribute("aria-label", "Go to slide " + (i + 1) + ": " + slideTitle(slide));
      b.title = (i + 1) + ". " + slideTitle(slide);
      progressDots.appendChild(b);
      dots.push(b);
    });
    progressDots.addEventListener("click", function (event) {
      var target = event.target.closest(".progress-dot");
      if (!target) return;
      showSlide(Number(target.getAttribute("data-goto")), 0);
    });
  }

  function updateChrome() {
    var slide = slides[currentIndex];
    var max = maxStep(slide);
    if (slideNoEl) slideNoEl.textContent = String(currentIndex + 1).padStart(2, "0");
    if (slideTitleEl) slideTitleEl.textContent = slideTitle(slide);
    if (progressFill) {
      var within = (currentStep + 1) / (max + 1);
      var pct = ((currentIndex + within) / slides.length) * 100;
      progressFill.style.width = pct.toFixed(2) + "%";
    }
    dots.forEach(function (dot, i) {
      dot.classList.toggle("is-active", i === currentIndex);
      if (i === currentIndex) dot.setAttribute("aria-current", "true");
      else dot.removeAttribute("aria-current");
    });
    if (overviewGrid) {
      Array.prototype.forEach.call(overviewGrid.querySelectorAll(".overview-item"), function (item) {
        item.classList.toggle("is-current", Number(item.getAttribute("data-goto")) === currentIndex);
      });
    }
  }

  function hashForState(index, step) {
    return "#slide-" + (index + 1) + (step > 0 ? "/step-" + step : "");
  }

  function rememberHash() {
    try {
      history.replaceState(null, "", hashForState(currentIndex, currentStep));
    } catch (ignore) {
      /* file:// in some browsers can reject replaceState; navigation still works. */
    }
  }

  /* ------------------------------------------------------------------------
     Slide transitions
     ------------------------------------------------------------------------ */
  function showSlide(index, step, options) {
    index = Math.max(0, Math.min(slides.length - 1, Number(index) || 0));
    var next = slides[index];
    step = Math.max(0, Math.min(maxStep(next), Number(step) || 0));

    var entering = !next.classList.contains("is-active");
    if (entering) {
      slides.forEach(function (slide) {
        slide.classList.remove("is-active");
      });
      Array.prototype.forEach.call(next.querySelectorAll("[data-reveal]"), function (el) {
        el.classList.remove("is-on");
      });
      if (traceDemoControl) traceDemoControl.pause();
      next.classList.add("is-active");
    }

    currentIndex = index;
    currentStep = step;
    updateChrome();
    rememberHash();

    if (entering) {
      requestAnimationFrame(function () {
        requestAnimationFrame(function () {
          if (slides[currentIndex] === next) applyReveals(next, currentStep);
        });
      });
    } else {
      applyReveals(next, currentStep);
    }
  }

  function nextStepOrSlide() {
    var slide = slides[currentIndex];
    var max = maxStep(slide);
    if (currentStep < max) {
      currentStep += 1;
      applyReveals(slide, currentStep);
      updateChrome();
      rememberHash();
      return;
    }
    if (currentIndex < slides.length - 1) {
      showSlide(currentIndex + 1, 0);
    }
  }

  function prevStepOrSlide() {
    if (currentStep > 0) {
      currentStep -= 1;
      applyReveals(slides[currentIndex], currentStep);
      updateChrome();
      rememberHash();
      return;
    }
    if (currentIndex > 0) {
      var prevIndex = currentIndex - 1;
      showSlide(prevIndex, maxStep(slides[prevIndex]));
    }
  }

  /* ------------------------------------------------------------------------
     Overview
     ------------------------------------------------------------------------ */
  function buildOverview() {
    if (!overviewGrid) return;
    var totalDuration = 0;
    slides.forEach(function (slide, i) {
      totalDuration += Number(slide.getAttribute("data-duration")) || 0;
      var item = document.createElement("button");
      item.type = "button";
      item.className = "overview-item";
      item.setAttribute("data-goto", String(i));

      var no = document.createElement("span");
      no.className = "overview-no";
      no.textContent = String(i + 1).padStart(2, "0");

      var copy = document.createElement("span");
      copy.className = "overview-copy";
      var title = document.createElement("strong");
      title.textContent = slideTitle(slide);
      var summary = document.createElement("small");
      summary.textContent = slide.getAttribute("data-summary") || "";
      copy.appendChild(title);
      copy.appendChild(summary);

      var time = document.createElement("span");
      time.className = "overview-time";
      time.textContent = formatDuration(slide.getAttribute("data-duration"));

      item.appendChild(no);
      item.appendChild(copy);
      item.appendChild(time);
      overviewGrid.appendChild(item);
    });
    if (overviewMeta) {
      overviewMeta.textContent =
        slides.length + " slides · approximately " + formatDuration(totalDuration) + " plus questions · click to jump";
    }
    overviewGrid.addEventListener("click", function (event) {
      var item = event.target.closest(".overview-item");
      if (!item) return;
      closeOverlays();
      showSlide(Number(item.getAttribute("data-goto")), 0);
    });
  }

  /* ------------------------------------------------------------------------
     Overlays
     ------------------------------------------------------------------------ */
  var overlays = Array.prototype.slice.call(document.querySelectorAll(".overlay"));
  var overviewOverlay = document.getElementById("overviewOverlay");
  var helpOverlay = document.getElementById("helpOverlay");
  var lastFocus = null;

  function closeOverlays() {
    if (!overlays.length) return;
    var wasOpen = overlays.some(function (o) {
      return o.classList.contains("is-open");
    });
    overlays.forEach(function (overlay) {
      overlay.classList.remove("is-open");
      overlay.setAttribute("aria-hidden", "true");
    });
    if (wasOpen && lastFocus && typeof lastFocus.focus === "function") {
      lastFocus.focus({ preventScroll: true });
    }
  }

  function openOverlay(overlay) {
    if (!overlay) return;
    lastFocus = document.activeElement;
    if (traceDemoControl) traceDemoControl.pause();
    overlays.forEach(function (o) {
      o.classList.remove("is-open");
      o.setAttribute("aria-hidden", "true");
    });
    overlay.classList.add("is-open");
    overlay.setAttribute("aria-hidden", "false");
    var close = overlay.querySelector("[data-overlay-close]");
    if (close) setTimeout(function () { close.focus({ preventScroll: true }); }, 30);
  }

  function toggleOverlay(overlay) {
    if (!overlay) return;
    if (overlay.classList.contains("is-open")) closeOverlays();
    else openOverlay(overlay);
  }

  document.addEventListener("click", function (event) {
    var closer = event.target.closest("[data-overlay-close]");
    if (closer) {
      closeOverlays();
      return;
    }
    var actionEl = event.target.closest("[data-action]");
    if (!actionEl) return;
    var action = actionEl.getAttribute("data-action");
    if (action === "home") {
      event.preventDefault();
      closeOverlays();
      showSlide(0, 0);
    } else if (action === "prev") {
      prevStepOrSlide();
    } else if (action === "next") {
      nextStepOrSlide();
    } else if (action === "overview") {
      toggleOverlay(overviewOverlay);
    } else if (action === "help") {
      toggleOverlay(helpOverlay);
    } else if (action === "fullscreen") {
      toggleFullscreen();
    }
  });

  /* ------------------------------------------------------------------------
     Fullscreen
     ------------------------------------------------------------------------ */
  function updateFullscreenButton() {
    var button = document.querySelector('[data-action="fullscreen"]');
    if (!button) return;
    var use = button.querySelector("use");
    var isFull = !!document.fullscreenElement;
    if (use) use.setAttribute("href", isFull ? "#i-minimize" : "#i-maximize");
    button.setAttribute("aria-label", isFull ? "Exit fullscreen" : "Toggle fullscreen");
    button.title = isFull ? "Exit fullscreen (F)" : "Fullscreen (F)";
  }

  function toggleFullscreen() {
    var root = document.documentElement;
    if (!document.fullscreenElement) {
      if (root.requestFullscreen) root.requestFullscreen().catch(function () {});
    } else if (document.exitFullscreen) {
      document.exitFullscreen().catch(function () {});
    }
  }

  document.addEventListener("fullscreenchange", updateFullscreenButton);

  /* ------------------------------------------------------------------------
     Keyboard
     ------------------------------------------------------------------------ */
  function anyOverlayOpen() {
    return overlays.some(function (overlay) {
      return overlay.classList.contains("is-open");
    });
  }

  document.addEventListener("keydown", function (event) {
    if (event.defaultPrevented || event.altKey || event.ctrlKey || event.metaKey) return;

    var key = event.key;

    if (key === "Escape") {
      if (anyOverlayOpen()) {
        event.preventDefault();
        closeOverlays();
      } else if (document.fullscreenElement) {
        event.preventDefault();
        if (document.exitFullscreen) document.exitFullscreen().catch(function () {});
      }
      return;
    }

    if (anyOverlayOpen()) {
      if (key === "o" || key === "O") {
        event.preventDefault();
        toggleOverlay(overviewOverlay);
      } else if (key === "?" || key === "h" || key === "H") {
        event.preventDefault();
        toggleOverlay(helpOverlay);
      }
      return;
    }

    var target = event.target;
    var field = target && target.closest && target.closest("input, select, textarea, [contenteditable='true']");
    if (field) return;

    var control = target && target.closest && target.closest("button, a");
    if (control && (key === " " || key === "Enter" || key === "Spacebar")) return;

    switch (key) {
      case "ArrowRight":
      case "ArrowDown":
      case "PageDown":
      case " ":
      case "Spacebar":
        event.preventDefault();
        nextStepOrSlide();
        break;
      case "ArrowLeft":
      case "ArrowUp":
      case "PageUp":
        event.preventDefault();
        prevStepOrSlide();
        break;
      case "Home":
        event.preventDefault();
        closeOverlays();
        showSlide(0, 0);
        break;
      case "End":
        event.preventDefault();
        closeOverlays();
        showSlide(slides.length - 1, maxStep(slides[slides.length - 1]));
        break;
      case "f":
      case "F":
        event.preventDefault();
        toggleFullscreen();
        break;
      case "o":
      case "O":
        event.preventDefault();
        toggleOverlay(overviewOverlay);
        break;
      case "?":
      case "h":
      case "H":
        event.preventDefault();
        toggleOverlay(helpOverlay);
        break;
      default:
        break;
    }
  });

  /* ------------------------------------------------------------------------
     Click-to-advance on the slide itself
     ------------------------------------------------------------------------ */
  deck.addEventListener("click", function (event) {
    // Use the dispatch-time path, not the live target: a demo button may
    // replace its own innerHTML before the click reaches the deck.
    var path = event.composedPath ? event.composedPath() : [event.target];
    for (var i = 0; i < path.length; i += 1) {
      var node = path[i];
      if (node && node.nodeType === 1 && node.matches &&
          node.matches("[data-interactive], button, a, input, select, textarea, label")) {
        return;
      }
    }
    var selection = window.getSelection && window.getSelection().toString();
    if (selection) return;
    nextStepOrSlide();
  });

  /* ------------------------------------------------------------------------
     Interactive demo · propagation
     ------------------------------------------------------------------------ */
  function initPropDemo() {
    var root = document.getElementById("propDemo");
    if (!root || !DATA.propagation || !DATA.propagation.steps) return;
    var steps = DATA.propagation.steps;
    var max = steps.length - 1;
    var current = 0;
    var groups = Array.prototype.slice.call(root.querySelectorAll("[data-prop-group]"));
    var label = document.getElementById("propStepLabel");
    var caption = document.getElementById("propCaption");
    var dotsWrap = document.getElementById("propDots");
    var prev = document.getElementById("propPrev");
    var next = document.getElementById("propNext");
    var reset = document.getElementById("propReset");
    var stepDots = [];

    if (dotsWrap) {
      steps.forEach(function (stepInfo, index) {
        var dot = document.createElement("button");
        dot.type = "button";
        dot.className = "step-dot";
        dot.textContent = String(index);
        dot.setAttribute("aria-label", "Show step " + index + ": " + stepInfo.label);
        dot.title = stepInfo.label;
        dot.addEventListener("click", function () {
          current = index;
          renderProp();
        });
        dotsWrap.appendChild(dot);
        stepDots.push(dot);
      });
    }

    function renderProp() {
      groups.forEach(function (el) {
        var need = Number(el.getAttribute("data-prop-group")) || 0;
        el.classList.toggle("is-on", current >= need);
        el.classList.toggle("is-current", current === need);
      });
      if (label) label.textContent = "Step " + current + " / " + max;
      if (caption) caption.textContent = steps[current].caption;
      if (prev) prev.disabled = current === 0;
      if (next) next.disabled = current === max;
      stepDots.forEach(function (dot, index) {
        dot.classList.toggle("is-active", index === current);
        if (index === current) dot.setAttribute("aria-current", "step");
        else dot.removeAttribute("aria-current");
      });
      root.setAttribute("data-step", String(current));
    }

    if (prev) prev.addEventListener("click", function () {
      if (current > 0) { current -= 1; renderProp(); }
    });
    if (next) next.addEventListener("click", function () {
      if (current < max) { current += 1; renderProp(); }
    });
    if (reset) reset.addEventListener("click", function () {
      current = 0;
      renderProp();
    });

    renderProp();
  }

  /* ------------------------------------------------------------------------
     Interactive demo · CLR/LALR merge
     ------------------------------------------------------------------------ */
  function initMergeDemo() {
    var root = document.getElementById("mergeDemo");
    if (!root || !DATA.merge) return;
    var arena = document.getElementById("mergeArena");
    var cells = document.getElementById("mergeCells");
    var verdict = document.getElementById("mergeVerdict");
    var caption = document.getElementById("mergeCaption");
    var modeButtons = Array.prototype.slice.call(root.querySelectorAll("[data-merge-mode]"));
    var mode = "clr";

    function renderCells(modeName) {
      if (!cells) return;
      var info = DATA.merge[modeName];
      cells.innerHTML = "";
      var table = document.createElement("div");
      table.className = "cell-table";
      var head = document.createElement("div");
      head.className = "cell-head";
      ["state", "d", "e"].forEach(function (text) {
        var span = document.createElement("span");
        span.textContent = text;
        head.appendChild(span);
      });
      table.appendChild(head);

      info.cells.forEach(function (cell) {
        var row = document.createElement("div");
        row.className = "cell-row" + (cell.conflict ? " is-conflict" : "");
        [cell.state, cell.d, cell.e].forEach(function (text) {
          var span = document.createElement("span");
          span.textContent = text;
          row.appendChild(span);
        });
        table.appendChild(row);
      });
      cells.appendChild(table);
    }

    function setMode(nextMode) {
      if (!DATA.merge[nextMode]) return;
      mode = nextMode;
      modeButtons.forEach(function (button) {
        var active = button.getAttribute("data-merge-mode") === mode;
        button.classList.toggle("is-active", active);
        button.setAttribute("aria-pressed", active ? "true" : "false");
      });
      if (arena) arena.classList.toggle("is-merged", mode === "lalr");
      root.setAttribute("data-mode", mode);
      var info = DATA.merge[mode];
      renderCells(mode);
      if (verdict) {
        verdict.textContent = info.verdict;
        verdict.classList.toggle("is-bad", mode === "lalr");
      }
      if (caption) caption.textContent = info.caption;
    }

    modeButtons.forEach(function (button) {
      button.addEventListener("click", function () {
        setMode(button.getAttribute("data-merge-mode"));
      });
    });

    setMode("clr");
  }

  /* ------------------------------------------------------------------------
     Interactive demo · parser trace
     ------------------------------------------------------------------------ */
  function initTraceDemo() {
    var root = document.getElementById("parserDemo");
    if (!root || !DATA.trace || !DATA.trace.rows) return;
    var rows = DATA.trace.rows;
    var last = rows.length - 1;
    var current = 0;
    var playing = false;
    var timer = null;

    var body = document.getElementById("traceBody");
    var stackWrap = document.getElementById("traceStack");
    var inputWrap = document.getElementById("traceInput");
    var actionBox = document.getElementById("traceAction");
    var lookupBox = document.getElementById("traceLookup");
    var counter = document.getElementById("traceCounter");
    var treePanel = document.getElementById("treePanel");
    var treeText = document.getElementById("treeText");
    var treeStatus = document.getElementById("treeStatus");
    var prev = document.getElementById("tracePrev");
    var next = document.getElementById("traceNext");
    var reset = document.getElementById("traceReset");
    var play = document.getElementById("tracePlay");
    var speed = document.getElementById("traceSpeed");

    if (body) {
      rows.forEach(function (row, index) {
        var tr = document.createElement("tr");
        tr.setAttribute("data-row", String(index));

        var stepCell = document.createElement("td");
        stepCell.textContent = String(row.step);

        var stackCell = document.createElement("td");
        row.stack.forEach(function (part, partIndex) {
          if (partIndex > 0) stackCell.appendChild(document.createTextNode(" "));
          var span = document.createElement("span");
          span.textContent = part[1];
          span.className = part[0] === "s" ? "st-token" : "sym-token";
          stackCell.appendChild(span);
        });

        var inputCell = document.createElement("td");
        row.input.forEach(function (token, tokenIndex) {
          if (tokenIndex > 0) inputCell.appendChild(document.createTextNode(" "));
          var span = document.createElement("span");
          span.textContent = token;
          span.className = "sym-token" + (token === "$" ? " dollar-token" : "");
          inputCell.appendChild(span);
        });

        var actionCell = document.createElement("td");
        actionCell.textContent = row.action;

        tr.appendChild(stepCell);
        tr.appendChild(stackCell);
        tr.appendChild(inputCell);
        tr.appendChild(actionCell);
        tr.addEventListener("click", function () {
          pausePlayback();
          setStep(index);
        });
        body.appendChild(tr);
      });
    }

    function setStep(index) {
      current = Math.max(0, Math.min(last, index));
      renderTrace();
    }

    function renderTrace() {
      var row = rows[current];
      var accepted = current === last;

      Array.prototype.forEach.call(body ? body.querySelectorAll("tr") : [], function (tr, index) {
        tr.classList.toggle("is-current", index === current);
      });

      if (stackWrap) {
        stackWrap.textContent = "";
        row.stack.forEach(function (part) {
          var chip = document.createElement("span");
          chip.className = part[0] === "s" ? "chip-state" : "chip-sym";
          chip.textContent = part[1];
          if (part[0] === "t" && part[1] === "$") chip.classList.add("is-dollar");
          stackWrap.appendChild(chip);
        });
      }

      if (inputWrap) {
        inputWrap.textContent = "";
        row.input.forEach(function (token) {
          var chip = document.createElement("span");
          chip.className = "chip-sym" + (token === "$" ? " is-dollar" : "");
          chip.textContent = token;
          inputWrap.appendChild(chip);
        });
      }

      if (actionBox) {
        actionBox.textContent = row.action;
        actionBox.classList.toggle("is-accept", row.actionKind === "accept");
        actionBox.classList.toggle("is-reduce", row.actionKind === "reduce");
      }

      if (lookupBox) {
        lookupBox.textContent = "";
        var main = document.createElement("span");
        main.className = "lookup-main";
        main.textContent = row.lookup;
        lookupBox.appendChild(main);
        if (row.goto) {
          var go = document.createElement("span");
          go.className = "lookup-goto";
          go.textContent = row.goto;
          lookupBox.appendChild(go);
        }
      }

      if (counter) counter.textContent = "Step " + current + " / " + last;

      if (treeText) treeText.textContent = accepted && DATA.trace.tree ? DATA.trace.tree.join("\n") : "";
      if (treePanel) treePanel.classList.toggle("is-visible", accepted);
      if (treeStatus) {
        treeStatus.textContent = accepted ? "accept · root S" : "appears at accept";
        treeStatus.classList.toggle("is-accepted", accepted);
      }

      if (prev) prev.disabled = current === 0;
      if (next) next.disabled = current === last;
      if (play) {
        play.innerHTML = playing
          ? '<svg class="icon icon-sm" aria-hidden="true"><use href="#i-pause"></use></svg><span>Pause</span>'
          : '<svg class="icon icon-sm" aria-hidden="true"><use href="#i-play"></use></svg><span>Play</span>';
      }
      root.setAttribute("data-step", String(current));
    }

    function speedMs() {
      if (!speed) return 900;
      var value = Number(speed.value);
      return Number.isFinite(value) && value > 0 ? value : 900;
    }

    function clearTimer() {
      if (timer) {
        clearTimeout(timer);
        timer = null;
      }
    }

    function pausePlayback() {
      playing = false;
      clearTimer();
      if (play) {
        play.innerHTML = '<svg class="icon icon-sm" aria-hidden="true"><use href="#i-play"></use></svg><span>Play</span>';
      }
    }

    function schedulePlayback() {
      clearTimer();
      timer = setTimeout(function () {
        if (!playing) return;
        if (current < last) {
          current += 1;
          renderTrace();
          if (current >= last) {
            pausePlayback();
          } else {
            schedulePlayback();
          }
        } else {
          pausePlayback();
        }
      }, speedMs());
    }

    function startPlayback() {
      if (current >= last) {
        current = 0;
        renderTrace();
      }
      playing = true;
      renderTrace();
      schedulePlayback();
    }

    function togglePlayback() {
      if (playing) {
        pausePlayback();
        renderTrace();
      } else {
        startPlayback();
      }
    }

    if (prev) prev.addEventListener("click", function () {
      pausePlayback();
      setStep(current - 1);
    });
    if (next) next.addEventListener("click", function () {
      pausePlayback();
      setStep(current + 1);
    });
    if (reset) reset.addEventListener("click", function () {
      pausePlayback();
      setStep(0);
    });
    if (play) play.addEventListener("click", togglePlayback);
    if (speed) speed.addEventListener("change", function () {
      if (playing) schedulePlayback();
    });

    renderTrace();
    return {
      pause: function () {
        if (playing) {
          pausePlayback();
          renderTrace();
        }
      }
    };
  }

  /* ------------------------------------------------------------------------
     Results · outcome summary + case explorer
     ------------------------------------------------------------------------ */
  function initResults() {
    var bars = document.getElementById("outcomeBars");
    var caseBody = document.getElementById("caseBody");
    var caseTabs = Array.prototype.slice.call(document.querySelectorAll("[data-case-grammar]"));
    if (!bars || !caseBody || !DATA.cases) return;

    var total = DATA.cases.length;
    var summary = DATA.summary || {};
    var modes = ["SLR", "LALR", "CLR"];

    // Overall outcome bars across all 26 cases.
    bars.textContent = "";
    var legend = document.createElement("div");
    legend.className = "bar-legend";
    [["accept", "accept"], ["reject", "reject"], ["blocked", "blocked"]].forEach(function (entry) {
      var item = document.createElement("span");
      var dot = document.createElement("i");
      dot.className = "legend-dot " + entry[0];
      item.appendChild(dot);
      item.appendChild(document.createTextNode(entry[0] === "blocked" ? "blocked (table conflict)" : entry[0]));
      legend.appendChild(item);
    });
    bars.appendChild(legend);

    modes.forEach(function (mode) {
      var s = summary[mode] || { accept: 0, reject: 0, blocked: 0 };
      var row = document.createElement("div");
      row.className = "bar-row";

      var label = document.createElement("span");
      label.className = "bar-label";
      label.textContent = mode + "(1)";

      var track = document.createElement("div");
      track.className = "bar-track";
      track.setAttribute("role", "img");
      track.setAttribute("aria-label",
        mode + "(1): " + s.accept + " accept, " + s.reject + " reject, " + s.blocked + " blocked out of " + total);
      ["accept", "reject", "blocked"].forEach(function (kind) {
        var count = Number(s[kind]) || 0;
        if (count <= 0) return;
        var seg = document.createElement("span");
        seg.className = "bar-seg " + kind;
        seg.style.width = ((count / total) * 100).toFixed(3) + "%";
        seg.title = kind + ": " + count + " of " + total;
        track.appendChild(seg);
      });

      var counts = document.createElement("span");
      counts.className = "bar-counts";
      counts.textContent = s.accept + " · " + s.reject + " · " + s.blocked;

      row.appendChild(label);
      row.appendChild(track);
      row.appendChild(counts);
      bars.appendChild(row);
    });

    function outcomeChip(text) {
      var span = document.createElement("span");
      span.className = "outcome " + text;
      span.textContent = text;
      return span;
    }

    function renderCases(grammar) {
      caseTabs.forEach(function (tab) {
        var active = tab.getAttribute("data-case-grammar") === grammar;
        tab.classList.toggle("is-active", active);
        tab.setAttribute("aria-selected", active ? "true" : "false");
      });
      caseBody.textContent = "";
      DATA.cases.filter(function (item) {
        return item.grammar === grammar;
      }).forEach(function (item) {
        var tr = document.createElement("tr");

        var id = document.createElement("td");
        id.className = "case-id";
        id.textContent = item.id;

        var input = document.createElement("td");
        input.className = "case-input";
        input.textContent = item.input === "" ? "(empty)" : item.input;

        var validity = document.createElement("td");
        validity.className = "case-validity " + (item.validity === "valid" ? "validity-valid" : "validity-invalid");
        validity.textContent = item.validity;

        tr.appendChild(id);
        tr.appendChild(input);
        tr.appendChild(validity);
        ["SLR", "LALR", "CLR"].forEach(function (mode) {
          var cell = document.createElement("td");
          cell.appendChild(outcomeChip(item[mode]));
          tr.appendChild(cell);
        });
        caseBody.appendChild(tr);
      });
    }

    caseTabs.forEach(function (tab) {
      tab.addEventListener("click", function () {
        renderCases(tab.getAttribute("data-case-grammar"));
      });
    });

    renderCases("a");
  }

  /* ------------------------------------------------------------------------
     GUI gallery
     ------------------------------------------------------------------------ */
  function initGallery() {
    var tabs = Array.prototype.slice.call(document.querySelectorAll("[data-gallery]"));
    var images = Array.prototype.slice.call(document.querySelectorAll("[data-shot]"));
    var caption = document.getElementById("galleryCaption");
    var label = document.getElementById("shotLabel");
    if (!tabs.length) return;

    function show(key) {
      tabs.forEach(function (tab) {
        var active = tab.getAttribute("data-gallery") === key;
        tab.classList.toggle("is-active", active);
        tab.setAttribute("aria-selected", active ? "true" : "false");
      });
      images.forEach(function (image) {
        image.classList.toggle("is-active", image.getAttribute("data-shot") === key);
      });
      var info = DATA.gallery && DATA.gallery[key];
      if (caption && info) caption.textContent = info.caption;
      if (label && info) label.textContent = info.file.split("/").pop();
    }

    tabs.forEach(function (tab) {
      tab.addEventListener("click", function () {
        show(tab.getAttribute("data-gallery"));
      });
    });

    show("grammar");
  }

  /* ------------------------------------------------------------------------
     Boot
     ------------------------------------------------------------------------ */
  function parseHash() {
    var match = /^#slide-(\d+)(?:\/step-(\d+))?$/.exec(window.location.hash || "");
    if (!match) return { index: 0, step: 0 };
    var index = Math.max(0, Math.min(slides.length - 1, Number(match[1]) - 1));
    return { index: index, step: match[2] ? Number(match[2]) : 0 };
  }

  buildDots();
  buildOverview();
  initPropDemo();
  initMergeDemo();
  traceDemoControl = initTraceDemo();
  initResults();
  initGallery();

  var start = parseHash();
  showSlide(start.index, start.step);

  window.addEventListener("hashchange", function () {
    var parsed = parseHash();
    if (parsed.index !== currentIndex || parsed.step !== currentStep) {
      showSlide(parsed.index, parsed.step);
    }
  });

  // The deck is usable as soon as the scripts have run.
  app.classList.add("is-ready");
})();
