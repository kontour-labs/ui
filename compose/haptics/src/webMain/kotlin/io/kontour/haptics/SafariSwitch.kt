package io.kontour.haptics

import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.JsAny
import kotlin.js.js

/**
 * Haptics in Safari on an iPhone, which has no Vibration API and whose makers have
 * said they won't add one.
 *
 * What it has is `<input type="checkbox" switch>`, which ticks as it goes over, and
 * only under a real finger: since iOS 26.5 a script's own click does nothing. So
 * an unseen one is laid over Compose's canvas, and hands on to it whatever a finger
 * does there.
 *
 * - **A press** ends with the browser clicking the switch, which ticks. That is
 *   refused unless something was played while the finger was lifting.
 * - **A drag** ticks when the switch finds itself on the other side of the finger,
 *   and turning its writing direction round puts it there. It only follows a finger
 *   that has been down for a fifth of a second, so what is asked for before that
 *   waits, and is one tick.
 *
 * It is laid over a canvas at the first touch on it, so the first touch isn't felt.
 * WebKit won't scroll a page from a switch, so a canvas in a page that scrolls is
 * left alone. A mouse goes straight to the canvas, and everything else that is drawn
 * over it is still over this.
 *
 * `null` in every other browser. The Svelte library does the same in
 * `svelte/packages/haptics/src/lib/switch.ts`, control by control.
 */
@OptIn(ExperimentalWasmJsInterop::class)
internal val safariSwitch: JsAny? by lazy { makeSafariSwitch() }

/** Plays one tick, if a finger is doing anything that can carry it. */
@OptIn(ExperimentalWasmJsInterop::class)
internal fun tick(on: JsAny): Unit = js("on.tick()")

@OptIn(ExperimentalWasmJsInterop::class)
private fun makeSafariSwitch(): JsAny? = js(
    """(function () {
    // An iPad has the switch and no motor, so it would have the cover for nothing.
    if (typeof document === 'undefined' || typeof navigator.vibrate === 'function' || !(navigator.maxTouchPoints > 0) ||
        !/iPhone|iPod/.test(navigator.userAgent) || typeof HTMLInputElement === 'undefined' || !('switch' in HTMLInputElement.prototype)) return null;

    // How long a switch has to be held before it follows the finger: WebKit's own, and a little over.
    var holdTime = 215;
    // How long a press may last, and how far it may stray, and still be one.
    var pressTime = 700, pressSlop = 10;
    var covers = [];
    // The cover the finger is on.
    var touched = null;
    // Whether a script's click still counts as a finger's, as it did before iOS 26.5. Asked by trying it.
    var scripted = true;

    function makeSwitch() {
        var input = document.createElement('input');
        input.type = 'checkbox';
        input.setAttribute('switch', '');
        input.setAttribute('aria-hidden', 'true');
        input.tabIndex = -1;
        ['click', 'input', 'change'].forEach(function (type) {
            input.addEventListener(type, function (event) { event.stopPropagation(); });
        });
        return input;
    }

    // Whether the page, or anything in it, scrolls with the canvas.
    function scrolls(canvas) {
        var page = document.scrollingElement;
        if (page && page.scrollHeight > page.clientHeight + 1 && getComputedStyle(page).overflowY !== 'hidden') return true;
        for (var it = canvas.getRootNode().host; it && it !== document.body && it !== page; it = it.parentElement || it.getRootNode().host) {
            if (it.scrollHeight > it.clientHeight + 1 && /auto|scroll/.test(getComputedStyle(it).overflowY)) return true;
        }
        return false;
    }

    function cover(canvas) {
        var layer = document.createElement('div'), input = makeSwitch();
        var x = 0, y = 0, at = 0, moved = false, asked = false, early = false, due = false;
        layer.setAttribute('aria-hidden', 'true');
        layer.style.cssText = 'position:absolute;inset:0;overflow:clip;-webkit-tap-highlight-color:transparent';
        // Taller than it is wide, and the finger always in its first half: then the way it is
        // written is all that says which side of the finger its thumb is on.
        input.style.cssText = 'all:unset;position:absolute;top:0;left:0;width:200%;height:300vmax;opacity:0;-webkit-tap-highlight-color:transparent';
        input.style.touchAction = canvas.style.touchAction;
        layer.appendChild(input);

        function held() { return performance.now() - at; }

        // The canvas captures the finger as it hears of it, and then has the rest of its pointer events itself.
        ['pointerdown', 'pointermove', 'pointerup', 'pointercancel'].forEach(function (type) {
            input.addEventListener(type, function (event) {
                if (type === 'pointerdown' && event.isPrimary) {
                    x = event.clientX; y = event.clientY; at = performance.now();
                    moved = asked = early = due = false;
                    touched = self;
                }
                canvas.dispatchEvent(new PointerEvent(type, {
                    bubbles: true, composed: true, cancelable: event.cancelable, view: window,
                    button: event.button, buttons: event.buttons, isPrimary: event.isPrimary,
                    pointerId: event.pointerId, pointerType: event.pointerType, pressure: event.pressure,
                    clientX: event.clientX, clientY: event.clientY, screenX: event.screenX, screenY: event.screenY,
                    width: event.width, height: event.height
                }));
            });
        });

        // Says whether the canvas wants the browser kept out of it.
        function pass(event) {
            return !canvas.dispatchEvent(new TouchEvent(event.type, {
                bubbles: true, composed: true, cancelable: event.cancelable, view: window,
                touches: Array.from(event.touches), targetTouches: Array.from(event.targetTouches),
                changedTouches: Array.from(event.changedTouches)
            }));
        }
        function refuse(event) { if (event.cancelable) event.preventDefault(); }

        input.addEventListener('touchstart', function (event) { if (pass(event)) refuse(event); }, { passive: false });
        input.addEventListener('touchmove', function (event) {
            var refused = pass(event), touch = event.touches[0];
            if (touch && Math.hypot(touch.clientX - x, touch.clientY - y) > pressSlop) moved = true;
            // The one move that has to reach the browser, whatever the drag thinks of it.
            if (due && held() >= holdTime) due = false;
            else if (refused) refuse(event);
        }, { passive: false });
        input.addEventListener('touchend', function (event) {
            var refused = pass(event);
            // Left alone, this clicks the switch, and that is a press's tick.
            if (moved || !asked || event.touches.length > 0 || held() >= pressTime) {
                refuse(event);
                // What the browser would have done, had the finger been on the canvas.
                if (!refused) canvas.focus({ preventScroll: true });
            }
            if (event.touches.length === 0) over();
        }, { passive: false });
        input.addEventListener('touchcancel', function (event) { pass(event); over(); });
        // The switch's own click would otherwise take the focus from a field, and the keyboard with it.
        input.addEventListener('mousedown', refuse);
        input.addEventListener('contextmenu', refuse);
        ['pointerenter', 'dragenter'].forEach(function (type) {
            input.addEventListener(type, function (event) { if (event.pointerType !== 'touch') self.show(false); });
        });

        function over() {
            if (touched === self) touched = null;
            // Set by script it lets go of the finger, or WebKit goes on holding it, and gives it
            // the next click on the page, even one on something outside the canvas. Then it is made
            // a switch again, or that click doesn't tick.
            setTimeout(function () {
                if (touched === self) return;
                input.checked = !input.checked;
                input.checked = false;
                input.removeAttribute('switch');
                input.style.direction = 'ltr';
                input.setAttribute('switch', '');
            });
        }

        var self = {
            canvas: canvas,
            show: function (shown) { layer.style.pointerEvents = shown ? '' : 'none'; },
            tick: function () {
                var before = held() < holdTime;
                asked = due = true;
                if (before && early) return;
                early = before;
                input.style.direction = input.style.direction === 'rtl' ? 'ltr' : 'rtl';
                // Asked so that the page is laid out: WebKit goes by the direction the switch was last drawn in.
                void input.offsetWidth;
            }
        };
        canvas.after(layer);
        return self;
    }

    window.addEventListener('pointerdown', function (event) {
        var canvas = event.composedPath()[0];
        if (event.pointerType !== 'touch' || !(canvas instanceof HTMLCanvasElement)) return;
        // Compose's own, and not a map that is drawn in one.
        if (!(canvas.getRootNode() instanceof ShadowRoot) || canvas.getAttribute('role') !== 'generic') return;
        covers = covers.filter(function (it) { return it.canvas.isConnected; });
        var own = covers.find(function (it) { return it.canvas === canvas; });
        if (scrolls(canvas)) return;
        if (own) own.show(true);
        else covers.push(cover(canvas));
    }, { capture: true, passive: true });

    return {
        tick: function () {
            if (touched) { touched.tick(); return; }
            if (!scripted || !document.body) return;
            var label = document.createElement('label'), input = makeSwitch();
            label.style.display = 'none';
            label.appendChild(input);
            input.addEventListener('click', function (event) { scripted = event.isTrusted; });
            document.body.appendChild(label);
            label.click();
            label.remove();
        }
    };
})()"""
)
