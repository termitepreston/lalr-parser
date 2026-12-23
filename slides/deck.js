/*
 * Group 9 LALR(1) parser slide deck — navigation and interactive demos.
 *
 * Presentation logic only. The demos replay the precomputed arrays in data.js;
 * no parser is implemented here and no value is fetched at runtime.
 */
(function () {
  "use strict";

  var DATA = window.LALR_DECK_DATA || {};
  var app = document.getElementById("deckApp");
  var deck = document.getElementById("deck");
  var slides = Array.prototype.slice.call(document.querySelectorAll(".slide"));
  if (!app || !deck || !slides.length) return;

  var currentIndex = -1;
  var tracePause = function () {};
  var overlays = Array.prototype.slice.call(document.querySelectorAll(".overlay"));
  var overviewOverlay = document.getElementById("overviewOverlay");
  var helpOverlay = document.getElementById("helpOverlay");
  var lastFocus = null;

  /* ------------------------------------------------------------------------
     Fixed 1600 × 900 stage scaling
     ------------------------------------------------------------------------ */
  function fitDeck() {
    var scale = Math.min(window.innerWidth / 1600, window.innerHeight / 900);
    document.documentElement.style.setProperty("--deck-scale", String(scale));
  }
  fitDeck();
  window.addEventListener("resize", fitDeck);

  function formatDuration(seconds) {
    var total = Math.max(0, Number(seconds) || 0);
    var minutes = Math.floor(total / 60);
    var rest = String(total % 60);
    return minutes + ":" + (rest.length < 2 ? "0" + rest : rest);
  }

  function slideTitle(slide) {
    return slide.getAttribute("data-title") ||
      (slide.querySelector("h2") && slide.querySelector("h2").textContent) ||
      "Slide";
  }

  /* ------------------------------------------------------------------------
     Chrome
     ------------------------------------------------------------------------ */
  var slideCounter = document.getElementById("slideCounter");
  var footerTitle = document.getElementById("footerTitle");
  var progressFill = document.getElementById("progressFill");
  var overviewGrid = document.getElementById("overviewGrid");
  var overviewTotal = document.getElementById("overviewTotal");
  var overviewItems = [];

  function buildOverview() {
    if (!overviewGrid) return;
    var totalSeconds = 0;
    slides.forEach(function (slide, index) {
      var duration = Number(slide.getAttribute("data-duration")) || 0;
      totalSeconds += duration;
      var item = document.createElement("button");
      item.type = "button";
      item.className = "overview-item";
      item.setAttribute("data-goto", String(index));

      var number = document.createElement("span");
      number.className = "ov-number";
      number.textContent = String(index + 1).padStart(2, "0");

      var durationEl = document.createElement("span");
      durationEl.className = "ov-duration";
      durationEl.textContent = formatDuration(duration);

      var title = document.createElement("span");
      title.className = "ov-title";
      title.textContent = slideTitle(slide);

      var summary = document.createElement("span");
      summary.className = "ov-summary";
      summary.textContent = slide.getAttribute("data-summary") || "";

      var head = document.createElement("span");
      head.className = "ov-head";
      head.appendChild(number);
      head.appendChild(title);
      head.appendChild(durationEl);

      item.appendChild(head);
      item.appendChild(summary);
      overviewGrid.appendChild(item);
      overviewItems.push(item);
    });
    if (overviewTotal) {
      overviewTotal.textContent = slides.length + " slides · " +
        formatDuration(totalSeconds) + " total";
    }
  }

  function updateChrome() {
    var slide = slides[currentIndex];
    if (!slide) return;
    if (slideCounter) {
      slideCounter.textContent = String(currentIndex + 1).padStart(2, "0") +
        " / " + String(slides.length).padStart(2, "0");
    }
    if (footerTitle) footerTitle.textContent = slideTitle(slide);
    if (progressFill) {
      progressFill.style.width = (((currentIndex + 1) / slides.length) * 100).toFixed(2) + "%";
    }
    overviewItems.forEach(function (item, index) {
      item.classList.toggle("is-current", index === currentIndex);
      if (index === currentIndex) item.setAttribute("aria-current", "true");
      else item.removeAttribute("aria-current");
    });
  }

  function rememberHash() {
    try {
      history.replaceState(null, "", "#slide-" + (currentIndex + 1));
    } catch (ignore) {
      /* file:// can reject replaceState in some browsers; navigation still works. */
    }
  }

  function showSlide(index, options) {
    index = Math.max(0, Math.min(slides.length - 1, Number(index) || 0));
    if (index !== 10) tracePause();
    slides.forEach(function (slide, i) {
      slide.classList.toggle("is-active", i === index);
      slide.setAttribute("aria-hidden", i === index ? "false" : "true");
    });
    currentIndex = index;
    updateChrome();
    if (!options || !options.silentHash) rememberHash();
  }

  function parseSlideIndex() {
    var match = window.location.hash.match(/#slide-(\d+)/);
    if (!match) return 0;
    return Number(match[1]) - 1;
  }

  /* ------------------------------------------------------------------------
     Overlays
     ------------------------------------------------------------------------ */
  function anyOverlayOpen() {
    return overlays.some(function (overlay) {
      return overlay.classList.contains("is-open");
    });
  }

  function closeOverlays(restoreFocus) {
    overlays.forEach(function (overlay) {
      overlay.classList.remove("is-open");
      overlay.setAttribute("aria-hidden", "true");
    });
    if (restoreFocus && lastFocus && lastFocus.focus) {
      lastFocus.focus({ preventScroll: true });
    }
    lastFocus = null;
  }

  function openOverlay(overlay) {
    if (!overlay) return;
    if (!anyOverlayOpen()) lastFocus = document.activeElement;
    tracePause();
    overlays.forEach(function (other) {
      other.classList.remove("is-open");
      other.setAttribute("aria-hidden", "true");
    });
    overlay.classList.add("is-open");
    overlay.setAttribute("aria-hidden", "false");
    var close = overlay.querySelector(".overlay-close");
    if (close) close.focus({ preventScroll: true });
  }

  function toggleOverlay(overlay) {
    if (!overlay) return;
    if (overlay.classList.contains("is-open")) closeOverlays(true);
    else openOverlay(overlay);
  }

  overlays.forEach(function (overlay) {
    overlay.addEventListener("click", function (event) {
      if (event.target === overlay) closeOverlays(true);
    });
  });

  if (overviewGrid) {
    overviewGrid.addEventListener("click", function (event) {
      var item = event.target.closest("[data-goto]");
      if (!item) return;
      closeOverlays(false);
      showSlide(Number(item.getAttribute("data-goto")));
    });
  }

  /* ------------------------------------------------------------------------
     Fullscreen and navigation
     ------------------------------------------------------------------------ */
  function updateFullscreenButton() {
    var button = document.getElementById("fullscreenButton");
    if (!button) return;
    var isFull = Boolean(document.fullscreenElement);
    button.textContent = isFull ? "Windowed" : "Full screen";
    button.setAttribute("aria-label", isFull ? "Exit full screen" : "Enter full screen");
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

  var nextSlide = function () {
    if (currentIndex < slides.length - 1) showSlide(currentIndex + 1);
  };
  var previousSlide = function () {
    if (currentIndex > 0) showSlide(currentIndex - 1);
  };

  document.addEventListener("click", function (event) {
    var actionEl = event.target.closest("[data-action]");
    if (!actionEl) return;
    var action = actionEl.getAttribute("data-action");
    if (action === "home") {
      event.preventDefault();
      closeOverlays(false);
      showSlide(0);
    } else if (action === "prev") {
      previousSlide();
    } else if (action === "next") {
      nextSlide();
    } else if (action === "overview") {
      toggleOverlay(overviewOverlay);
    } else if (action === "help") {
      toggleOverlay(helpOverlay);
    } else if (action === "fullscreen") {
      toggleFullscreen();
    } else if (action === "close-overlay") {
      closeOverlays(true);
    }
  });

  document.addEventListener("keydown", function (event) {
    if (event.defaultPrevented || event.altKey || event.ctrlKey || event.metaKey) return;
    var key = event.key;

    if (key === "Escape") {
      if (anyOverlayOpen()) {
        event.preventDefault();
        closeOverlays(true);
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
    var field = target && target.closest &&
      target.closest("input, select, textarea, [contenteditable='true']");
    if (field) return;

    var control = target && target.closest && target.closest("button, a");
    if (control && (key === " " || key === "Spacebar" || key === "Enter")) return;

    switch (key) {
      case "ArrowRight":
      case "ArrowDown":
      case "PageDown":
      case " ":
      case "Spacebar":
        event.preventDefault();
        nextSlide();
        break;
      case "ArrowLeft":
      case "ArrowUp":
      case "PageUp":
        event.preventDefault();
        previousSlide();
        break;
      case "Home":
        event.preventDefault();
        closeOverlays(false);
        showSlide(0);
        break;
      case "End":
        event.preventDefault();
        closeOverlays(false);
        showSlide(slides.length - 1);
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

  /* Clicking the slide background advances. Interactive regions do not. */
  deck.addEventListener("click", function (event) {
    if (anyOverlayOpen()) return;
    var path = event.composedPath ? event.composedPath() : [event.target];
    for (var i = 0; i < path.length; i += 1) {
      var node = path[i];
      if (node && node.nodeType === 1 && node.matches &&
          node.matches("[data-interactive], button, a, input, select, textarea, table, " +
            ".code, .prop-grid, .merge-demo, .parser-demo, .gallery-grid, " +
            ".screenshot-frame, .title-links, .overlay, .case-tabs, .demo-controls")) {
        return;
      }
    }
    var selection = window.getSelection && window.getSelection().toString();
    if (selection) return;
    nextSlide();
  });

  window.addEventListener("hashchange", function () {
    var index = parseSlideIndex();
    if (index !== currentIndex) {
      closeOverlays(false);
      showSlide(index, { silentHash: true });
    }
  });

  /* ------------------------------------------------------------------------
     Interactive demo · LALR propagation (grammar a)
     ------------------------------------------------------------------------ */
  function initPropDemo() {
    var code = document.getElementById("propCode");
    if (!code || !DATA.propagation || !DATA.propagation.steps) return;
    var steps = DATA.propagation.steps;
    var max = steps.length - 1;
    var current = 0;
    var lines = Array.prototype.slice.call(code.querySelectorAll("[data-line]"));
    var groups = Array.prototype.slice.call(document.querySelectorAll("#slide-7 [data-group]"));
    var finalRows = Array.prototype.slice.call(document.querySelectorAll("#slide-7 [data-final-step]"));
    var dots = Array.prototype.slice.call(document.querySelectorAll("#slide-7 [data-prop-step]"));
    var prev = document.getElementById("propPrev");
    var next = document.getElementById("propNext");
    var reset = document.getElementById("propReset");
    var count = document.getElementById("propStepCount");
    var label = document.getElementById("propStepLabel");
    var text = document.getElementById("propStepText");
    var lineMap = [[1], [2, 3], [5], [6], [4, 5, 6], [7], [8]];
    var currentGroups = [[0], [1], [2], [3], [2, 3], [], []];
    var groupRevealAt = [0, 1, 2, 3];
    var captions = [
      "The state-0 kernel item [S' → • S] is seeded with $. Every other kernel lookahead set starts empty; the item is closed with the dummy lookahead #.",
      "Closure adds [S → • L = R, #] and [S → • R, #] for the nonterminal following the dot.",
      "The suffix = R is not nullable and FIRST(= R) = {=}. The L items reached through S → • L = R therefore receive = as a spontaneous lookahead.",
      "The path S → • R → R → • L reaches the same L items with #. This # marks a propagation edge; it is not a final lookahead.",
      "On the transition labeled *, [L → • * R, =] supplies state 1's kernel with the spontaneous lookahead =; [L → • * R, #] creates the propagation edge from the state-0 kernel.",
      "After the fixed point, the seed $ has been copied along the propagation edge. State 1's kernel [L → * • R] has {=, $}; no # remains.",
      "States 4 and 6 both contain [R → L •]. State 4 has $ only; state 6 has {=, $}. FOLLOW(R) = {=, $}, so SLR produces s8 and r5 in state 4 on =; the LALR table does not."
    ];

    function render() {
      var activeLines = lineMap[current] || [];
      lines.forEach(function (line) {
        line.classList.toggle("is-active", activeLines.indexOf(Number(line.getAttribute("data-line"))) !== -1);
      });

      var activeGroups = currentGroups[current] || [];
      groups.forEach(function (group) {
        var id = Number(group.getAttribute("data-group"));
        group.classList.toggle("is-current", activeGroups.indexOf(id) !== -1);
        group.classList.toggle("is-future", current < groupRevealAt[id]);
      });

      finalRows.forEach(function (row) {
        var at = Number(row.getAttribute("data-final-step"));
        row.classList.toggle("is-future", current < at);
        row.classList.toggle("is-current", (current === 5 && at === 5) || (current === 6 && at === 6));
      });

      dots.forEach(function (dot) {
        var on = Number(dot.getAttribute("data-prop-step")) === current;
        dot.classList.toggle("is-active", on);
        if (on) dot.setAttribute("aria-current", "true");
        else dot.removeAttribute("aria-current");
      });

      if (count) count.textContent = "Step " + current + " / " + max;
      if (label) {
        label.textContent = "Step " + current + " · " + (steps[current].label || "");
      }
      if (text) text.textContent = captions[current] || steps[current].caption || "";
      if (prev) prev.disabled = current === 0;
      if (next) next.disabled = current === max;
    }

    function setStep(value) {
      current = Math.max(0, Math.min(max, Number(value) || 0));
      render();
    }

    if (prev) prev.addEventListener("click", function () { setStep(current - 1); });
    if (next) next.addEventListener("click", function () { setStep(current + 1); });
    if (reset) reset.addEventListener("click", function () { setStep(0); });
    dots.forEach(function (dot) {
      dot.addEventListener("click", function () {
        setStep(Number(dot.getAttribute("data-prop-step")));
      });
    });
    setStep(0);
  }

  /* ------------------------------------------------------------------------
     Interactive demo · CLR/LALR merge (grammar b)
     ------------------------------------------------------------------------ */
  function initMergeDemo() {
    var merge = DATA.merge;
    if (!merge) return;
    var root = document.querySelector(".merge-demo");
    if (!root) return;
    var buttons = Array.prototype.slice.call(root.querySelectorAll("[data-merge-mode]"));
    var views = Array.prototype.slice.call(root.querySelectorAll("[data-merge-view]"));
    var verdict = document.getElementById("mergeVerdict");
    var tbody = document.querySelector("#mergeConflictTable tbody");

    function renderTable(modeName) {
      if (!tbody) return;
      var cells = (merge[modeName] && merge[modeName].cells) || [];
      tbody.innerHTML = "";
      cells.forEach(function (cell) {
        var row = document.createElement("tr");
        var state = document.createElement("td");
        state.textContent = cell.state;
        var d = document.createElement("td");
        d.textContent = cell.d;
        var e = document.createElement("td");
        e.textContent = cell.e;
        var conflict = document.createElement("td");
        conflict.textContent = cell.conflict ? "reduce/reduce" : "none";
        if (cell.conflict) {
          d.className = "conflict";
          e.className = "conflict";
        }
        row.appendChild(state);
        row.appendChild(d);
        row.appendChild(e);
        row.appendChild(conflict);
        tbody.appendChild(row);
      });
    }

    function setMode(modeName) {
      var info = merge[modeName];
      if (!info) return;
      buttons.forEach(function (button) {
        button.setAttribute("aria-pressed", button.getAttribute("data-merge-mode") === modeName ? "true" : "false");
      });
      views.forEach(function (view) {
        view.hidden = view.getAttribute("data-merge-view") !== modeName;
      });
      if (verdict) verdict.textContent = info.verdict || "";
      renderTable(modeName);
    }

    buttons.forEach(function (button) {
      button.addEventListener("click", function () {
        setMode(button.getAttribute("data-merge-mode"));
      });
    });
    setMode("lalr");
  }

  /* ------------------------------------------------------------------------
     Interactive demo · parser trace (grammar a, id = id)
     ------------------------------------------------------------------------ */
  function initTraceDemo() {
    var trace = DATA.trace;
    if (!trace || !trace.rows) return;
    var rows = trace.rows;
    var max = rows.length - 1;
    var current = 0;
    var timer = null;
    var body = document.getElementById("traceBody");
    var tableRows = [];
    var lineMap = {
      shift: [10, 11],
      reduce: [12, 13, 14, 15],
      accept: [5, 6, 7],
      error: [8, 9]
    };
    var code = document.getElementById("parserCode");
    var lines = code ? Array.prototype.slice.call(code.querySelectorAll("[data-line]")) : [];
    var stackEl = document.getElementById("traceStack");
    var inputEl = document.getElementById("traceInput");
    var actionEl = document.getElementById("traceAction");
    var stateEl = document.getElementById("traceState");
    var lookupEl = document.getElementById("traceLookup");
    var gotoEl = document.getElementById("traceGoto");
    var count = document.getElementById("traceCount");
    var prev = document.getElementById("tracePrev");
    var next = document.getElementById("traceNext");
    var play = document.getElementById("tracePlay");
    var reset = document.getElementById("traceReset");
    var speed = document.getElementById("traceSpeed");

    function displayAction(row) {
      return row.action;
    }

    rows.forEach(function (row, index) {
      var tr = document.createElement("tr");
      var step = document.createElement("td");
      step.className = "trace-step";
      step.textContent = row.step;
      var stack = document.createElement("td");
      stack.textContent = row.stack.map(function (part) { return part[1]; }).join(" ");
      var input = document.createElement("td");
      input.textContent = row.input.join(" ");
      var action = document.createElement("td");
      action.className = "trace-action";
      action.textContent = displayAction(row);
      tr.appendChild(step);
      tr.appendChild(stack);
      tr.appendChild(input);
      tr.appendChild(action);
      tr.addEventListener("click", function () {
        stopPlayback();
        setStep(index);
      });
      body.appendChild(tr);
      tableRows.push(tr);
    });

    function render() {
      var row = rows[current];
      var activeLines = lineMap[row.actionKind] || [];

      lines.forEach(function (line) {
        line.classList.toggle("is-active", activeLines.indexOf(Number(line.getAttribute("data-line"))) !== -1);
      });
      tableRows.forEach(function (tr, index) {
        tr.classList.toggle("is-current", index === current);
      });

      if (stackEl) {
        stackEl.innerHTML = "";
        var lastStateIndex = -1;
        row.stack.forEach(function (part, index) {
          if (part[0] === "s") lastStateIndex = index;
        });
        row.stack.forEach(function (part, index) {
          var li = document.createElement("li");
          li.className = "stack-part " + (part[0] === "s" ? "state" : "symbol");
          if (part[0] === "s" && index === lastStateIndex) li.classList.add("is-top");
          li.textContent = part[1];
          stackEl.appendChild(li);
        });
      }

      if (inputEl) {
        inputEl.innerHTML = "";
        row.input.forEach(function (token, index) {
          var li = document.createElement("li");
          li.className = "input-token";
          if (index === 0) li.classList.add("is-next");
          li.textContent = token;
          inputEl.appendChild(li);
        });
      }

      var topState = "";
      row.stack.forEach(function (part) {
        if (part[0] === "s") topState = part[1];
      });
      if (actionEl) actionEl.textContent = row.action;
      if (stateEl) stateEl.textContent = topState;
      if (lookupEl) lookupEl.textContent = row.lookup || "—";
      if (gotoEl) gotoEl.textContent = row.goto || "—";
      if (count) count.textContent = "Step " + current + " / " + max;
      if (prev) prev.disabled = current === 0;
      if (next) next.disabled = current === max;
    }

    function setStep(value) {
      current = Math.max(0, Math.min(max, Number(value) || 0));
      render();
    }

    function speedMs() {
      return Math.max(200, Number(speed && speed.value) || 1000);
    }

    function setPlayLabel(playing) {
      if (!play) return;
      play.textContent = playing ? "Pause" : "Play";
      play.setAttribute("aria-pressed", playing ? "true" : "false");
    }

    function stopPlayback() {
      if (timer) {
        clearInterval(timer);
        timer = null;
      }
      setPlayLabel(false);
    }

    function startPlayback() {
      stopPlayback();
      if (current >= max) setStep(0);
      setPlayLabel(true);
      timer = setInterval(function () {
        if (current >= max) {
          stopPlayback();
          return;
        }
        setStep(current + 1);
        if (current >= max) stopPlayback();
      }, speedMs());
    }

    function togglePlayback() {
      if (timer) stopPlayback();
      else startPlayback();
    }

    if (prev) prev.addEventListener("click", function () { stopPlayback(); setStep(current - 1); });
    if (next) next.addEventListener("click", function () { stopPlayback(); setStep(current + 1); });
    if (reset) reset.addEventListener("click", function () { stopPlayback(); setStep(0); });
    if (play) play.addEventListener("click", togglePlayback);
    if (speed) {
      speed.addEventListener("change", function () {
        if (timer) startPlayback();
      });
    }

    tracePause = stopPlayback;
    setStep(0);
  }

  /* ------------------------------------------------------------------------
     Results · Appendix B filters
     ------------------------------------------------------------------------ */
  function initResults() {
    if (!DATA.cases || !DATA.cases.length) return;
    var tabs = Array.prototype.slice.call(document.querySelectorAll("[data-case-grammar]"));
    var body = document.getElementById("caseRows");
    var count = document.getElementById("caseCount");
    var summary = document.getElementById("caseSummary");
    if (!body) return;

    function outcomeCell(value) {
      var td = document.createElement("td");
      td.className = "case-outcome";
      if (value === "blocked") td.classList.add("blocked");
      td.textContent = value;
      return td;
    }

    function render(grammar) {
      var cases = DATA.cases.filter(function (item) {
        return item.grammar === grammar;
      });
      body.innerHTML = "";
      cases.forEach(function (item) {
        var row = document.createElement("tr");
        var id = document.createElement("td");
        id.className = "case-id";
        id.textContent = item.id;
        var input = document.createElement("td");
        input.className = "case-input";
        input.textContent = item.input === "" ? "empty" : item.input;
        var validity = document.createElement("td");
        validity.textContent = item.validity;
        row.appendChild(id);
        row.appendChild(input);
        row.appendChild(validity);
        row.appendChild(outcomeCell(item.SLR));
        row.appendChild(outcomeCell(item.LALR));
        row.appendChild(outcomeCell(item.CLR));
        body.appendChild(row);
      });
      if (count) count.textContent = cases.length + " cases";
      tabs.forEach(function (tab) {
        var active = tab.getAttribute("data-case-grammar") === grammar;
        tab.classList.toggle("is-active", active);
        tab.setAttribute("aria-pressed", active ? "true" : "false");
      });
    }

    if (summary && DATA.summary) {
      summary.textContent =
        "SLR(1): " + DATA.summary.SLR.accept + " / " + DATA.summary.SLR.reject + " / " + DATA.summary.SLR.blocked +
        " · LALR(1): " + DATA.summary.LALR.accept + " / " + DATA.summary.LALR.reject + " / " + DATA.summary.LALR.blocked +
        " · CLR(1): " + DATA.summary.CLR.accept + " / " + DATA.summary.CLR.reject + " / " + DATA.summary.CLR.blocked +
        " (accept / reject / blocked).";
    }

    tabs.forEach(function (tab) {
      tab.addEventListener("click", function () {
        render(tab.getAttribute("data-case-grammar"));
      });
    });
    render("a");
  }

  /* ------------------------------------------------------------------------
     Screenshot gallery
     ------------------------------------------------------------------------ */
  function initGallery() {
    var gallery = DATA.gallery;
    if (!gallery) return;
    var order = ["grammar", "itemsets", "tables", "parse"];
    var captions = {
      grammar: "Grammar phase for sample A after Analyze. Diagnostics sit beside the numbered, augmented grammar; production 0 is listed separately.",
      itemsets: "LALR(1) Item Sets view. Merged state names such as <span class=\"math\">I<sub>1,9</sub></span> list the canonical CLR constituents; the detail shows the propagation-final lookaheads.",
      tables: "Tables phase, LALR(1) view for sample B. The two reduce/reduce conflict cells remain visible and are listed with their actions.",
      parse: "Parse phase for sample A at a reduce step. The trace, current configuration, and the ACTION/GOTO lookup are displayed."
    };
    var alt = {
      grammar: "Real application capture of the Grammar phase for sample A",
      itemsets: "Real application capture of the LALR(1) Item Sets merge view for sample A",
      tables: "Real application capture of the LALR(1) Tables phase for sample B with conflicts",
      parse: "Real application capture of the Parse phase for sample A at a reduce step"
    };
    var tabsRoot = document.getElementById("galleryTabs");
    var image = document.getElementById("galleryImage");
    var caption = document.getElementById("galleryCaption");
    if (!tabsRoot || !image || !caption) return;

    function show(key) {
      var info = gallery[key];
      if (!info) return;
      Array.prototype.forEach.call(tabsRoot.children, function (button) {
        var active = button.getAttribute("data-gallery") === key;
        button.classList.toggle("is-active", active);
        button.setAttribute("aria-selected", active ? "true" : "false");
      });
      image.src = info.file;
      image.alt = alt[key] || "Application screenshot";
      caption.innerHTML = captions[key] || info.caption || "";
    }

    order.forEach(function (key) {
      var info = gallery[key];
      if (!info) return;
      var button = document.createElement("button");
      button.type = "button";
      button.className = "gallery-tab";
      button.setAttribute("role", "tab");
      button.setAttribute("data-gallery", key);
      button.textContent = key === "itemsets" ? "LALR Item Sets" : info.label;
      button.addEventListener("click", function () { show(key); });
      tabsRoot.appendChild(button);
    });
    show("grammar");
  }

  /* ------------------------------------------------------------------------
     Boot
     ------------------------------------------------------------------------ */
  buildOverview();
  initPropDemo();
  initMergeDemo();
  initTraceDemo();
  initResults();
  initGallery();
  showSlide(parseSlideIndex(), { silentHash: true });
  updateFullscreenButton();
})();
